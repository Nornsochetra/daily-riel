package com.dailyriel.api.backup.service;

import com.dailyriel.common.api.*;
import com.dailyriel.common.domain.Category.Kind;
import com.dailyriel.common.domain.MoneyEntry.Currency;
import com.dailyriel.common.exception.BusinessException;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Component;

@Component
class PrototypeBackupReader {
    private static final long MAX_SAFE = 9_007_199_254_740_991L;
    private final ObjectReader reader;
    PrototypeBackupReader(ObjectMapper mapper) {
        reader = mapper.readerFor(JsonNode.class).with(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
                .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    }

    PrototypeBackup read(byte[] bytes) {
        JsonNode wrapper;
        try { wrapper = reader.readTree(bytes); }
        catch (IOException e) { throw invalid("file", "Cannot read this JSON file"); }
        if (wrapper == null || !"Moto Money".equals(wrapper.path("app").asText())) throw invalid("app", "Expected a Moto Money backup");
        int version = (int) integer(wrapper.get("version"), 1, Integer.MAX_VALUE, "version");
        JsonNode data = wrapper.path("data");
        int schema = data.has("schemaVersion") ? (int) integer(data.get("schemaVersion"), 1, Integer.MAX_VALUE, "schemaVersion") : 2;
        if (version > 2 || schema > 4) throw new BusinessException(StatusCode.NEWER_BACKUP);
        if (version != 2 || schema < 2 || !data.path("version").isIntegralNumber() || data.path("version").longValue() != 2)
            throw invalid("version", "Unsupported prototype backup format");
        LocalDate exported = date(wrapper.get("exportedAt"), "exportedAt");
        int rate = (int) integer(data.get("rate"), 1, Integer.MAX_VALUE, "rate");
        long salary = integer(data.get("salary"), 1, MAX_SAFE, "salary");
        var days = array(data, "paydays", true);
        if (days.size() != 2) throw invalid("paydays", "Expected two paydays");
        int first = (int) integer(days.get(0), 1, 28, "paydays[0]"), second = (int) integer(days.get(1), 1, 28, "paydays[1]");
        if (first == second) throw invalid("paydays", "Paydays must differ");

        var catalogue = new EnumMap<Kind, LinkedHashMap<String, Boolean>>(Kind.class);
        catalogue.put(Kind.EXPENSE, categories(data, "categories", true, schema < 4));
        catalogue.put(Kind.INCOME, categories(data, "incomeCategories", false, false));
        if (schema < 4 || !data.has("incomeCategories"))
            for (String name : List.of("Salary","OT","Bonus","Gift / family","Other")) catalogue.get(Kind.INCOME).putIfAbsent(name, false);

        var incomes = rows(data, "incomes", Kind.INCOME, catalogue, schema);
        var expenses = rows(data, "expenses", Kind.EXPENSE, catalogue, schema);
        var deferred = deferred(data);
        var legacy = new LinkedHashMap<String, Integer>();
        if (schema < 4) migratePeriods(data, catalogue, incomes, expenses, rate, first, deferred, legacy);

        var shortcuts = new ArrayList<PrototypeBackup.Shortcut>();
        var favIds = new HashSet<String>();
        for (JsonNode row : array(data, "favourites", true)) {
            String p = "favourites[" + shortcuts.size() + "]";
            String id = unique(row, favIds, p);
            var currency = currency(row, p);
            var name = text(row, "name", 100, p);
            var category = text(row, "category", 100, p);
            if (schema < 4) category = category.equals("Bills") ? "Other" : phone(category);
            catalogue.get(Kind.EXPENSE).putIfAbsent(category, false);
            shortcuts.add(new PrototypeBackup.Shortcut(id, name, category, amount(row, currency, p), currency));
        }
        return new PrototypeBackup(exported, schema, first, second, salary, rate, catalogue, shortcuts, incomes, expenses, deferred, legacy,
                ImportedMovements.read(data));
    }

    private static LinkedHashMap<String, Boolean> categories(JsonNode data, String key, boolean required, boolean legacy) {
        var result = new LinkedHashMap<String, Boolean>();
        int i = 0;
        for (var row : array(data, key, required)) {
            String p = key + "[" + i++ + "]";
            String name = text(row, "name", 100, p);
            if (!row.path("hidden").isBoolean()) throw invalid(p + ".hidden", "Expected true or false");
            if (legacy && name.equals("Bills")) continue;
            String normalized = legacy ? phone(name) : name;
            if (result.putIfAbsent(normalized, row.get("hidden").booleanValue()) != null && !legacy)
                throw invalid(p + ".name", "Duplicate category");
        }
        return result;
    }

    private static List<PrototypeBackup.Row> rows(JsonNode data, String key, Kind kind,
            Map<Kind, LinkedHashMap<String, Boolean>> catalogue, int schema) {
        var result = new ArrayList<PrototypeBackup.Row>();
        var ids = new HashSet<String>();
        for (var row : array(data, key, true)) {
            String p = key + "[" + result.size() + "]";
            String id = unique(row, ids, p);
            var currency = currency(row, p);
            String category = text(row, kind == Kind.INCOME && !row.hasNonNull("category") ? "type" : "category", 100, p);
            if (!row.path("note").isTextual() || row.get("note").textValue().length() > 500)
                throw invalid(p + ".note", "Expected a note of at most 500 characters");
            String note = row.get("note").textValue();
            if (schema < 4 && row.path("fromPayday").asBoolean(false)) category = kind == Kind.INCOME ? "Salary" : billCategory(note);
            else if (schema < 4 && kind == Kind.EXPENSE) category = phone(category);
            catalogue.get(kind).putIfAbsent(category, false);
            int rate = (int) integer(row.get("rate"), 1, Integer.MAX_VALUE, p + ".rate");
            long usd = integer(row.get("usd"), 0, MAX_SAFE, p + ".usd");
            result.add(new PrototypeBackup.Row(id, date(row.get("date"), p + ".date"), category, amount(row, currency, p),
                    currency, rate, usd, note.strip().equals(category.strip()) ? "" : note));
        }
        return result;
    }

    // V2/V3 stored some salaries and bills inside pay periods. Mirror the prototype's migration
    // and keep the original period and bill data in the retained source file.
    private static void migratePeriods(JsonNode data, Map<Kind, LinkedHashMap<String, Boolean>> catalogue,
            List<PrototypeBackup.Row> incomes, List<PrototypeBackup.Row> expenses, int rate, int first,
            Map<String,Integer> deferred, Map<String,Integer> legacy) {
        var periods = array(data, "periods", false);
        var bills = array(data, "bills", false);
        legacy.put("periods", periods.size());
        legacy.put("billTemplates", bills.size());
        var paidIncome = paydayIds(data.path("incomes"));
        var paidExpense = paydayIds(data.path("expenses"));
        var openings = new HashSet<String>();
        for (var row : array(data, "startingMoney", false)) openings.add(row.path("legacyPeriodId").asText(""));
        var periodIds = new HashSet<String>();
        int index = 0;
        for (var period : periods) {
            String p = "periods[" + index++ + "]";
            String id = unique(period, periodIds, p);
            LocalDate start = date(period.get("start"), p + ".start");
            date(period.get("end"), p + ".end");
            long salary = integer(period.get("salary"), 0, MAX_SAFE, p + ".salary");
            long billTotal = integer(period.get("bills"), 0, MAX_SAFE, p + ".bills");
            if (period.hasNonNull("opening") && integer(period.get("opening"), 0, MAX_SAFE, p + ".opening") > 0 && openings.add(id))
                deferred.merge("startingMoney", 1, Integer::sum);
            if (salary > 0 && !paidIncome.contains(id)) {
                catalogue.get(Kind.INCOME).putIfAbsent("Salary",false);
                incomes.add(new PrototypeBackup.Row(id, start, "Salary", BigDecimal.valueOf(salary,2), Currency.USD, rate, salary, ""));
            }
            if (billTotal == 0 || paidExpense.contains(id)) continue;
            String payday = start.getDayOfMonth() == first ? "FIRST" : "SECOND";
            List<JsonNode> items = new ArrayList<>();
            boolean explicit = period.hasNonNull("billItems");
            for (var bill : explicit ? array(period,"billItems",true) : bills) {
                if (explicit || Set.of(payday,"BOTH").contains(bill.path("payday").asText())) items.add(bill);
            }
            long sum = 0;
            for (var bill : items) {
                long n = integer(bill.get("amount"),0,MAX_SAFE,p+".billItems.amount");
                if (n > MAX_SAFE - sum) throw invalid(p + ".bills", "Bill total exceeds the supported range");
                sum += n;
            }
            if (!explicit && sum != billTotal) {
                expenses.add(legacyBill(id, start, "Historical expense", billTotal, rate, catalogue));
            } else {
                for (var bill : items) if (bill.path("amount").longValue() > 0)
                    expenses.add(legacyBill(id,start,text(bill,"name",500,p+".billItems"),bill.get("amount").longValue(),rate,catalogue));
            }
        }
    }

    private static PrototypeBackup.Row legacyBill(String id, LocalDate start, String note, long cents, int rate,
            Map<Kind, LinkedHashMap<String, Boolean>> catalogue) {
        String category = billCategory(note);
        catalogue.get(Kind.EXPENSE).putIfAbsent(category,false);
        return new PrototypeBackup.Row(id,start,category,BigDecimal.valueOf(cents,2),Currency.USD,rate,cents,note);
    }
    private static Set<String> paydayIds(JsonNode rows) {
        Set<String> ids = new HashSet<>();
        for (var row : rows) if (row.path("fromPayday").asBoolean(false)) ids.add(row.path("periodId").asText(""));
        return ids;
    }
    private static String phone(String name) { return name.equals("Phone/Internet") ? "Phone card/Internet" : name; }
    private static String billCategory(String note) {
        String n = note.toLowerCase(Locale.ROOT);
        return n.contains("family") ? "Family" : n.contains("phone") || n.contains("internet") ? "Phone card/Internet" : "Other";
    }

    private static Map<String,Integer> deferred(JsonNode data) {
        var result = new LinkedHashMap<String,Integer>();
        var goals = array(data,"goals",true);
        var moves = array(data,"goalEntries",true);
        var loans = array(data,"loans",true);
        var opening = array(data,"startingMoney",false);
        var goalIds = new HashSet<String>();
        for(var g:goals) {
            unique(g,goalIds,"goals"); text(g,"name",Integer.MAX_VALUE,"goals"); date(g.get("started"),"goals.started");
            integer(g.get("initialSaved"),0,MAX_SAFE,"goals.initialSaved");
            if(!Set.of("active","done","archived").contains(g.path("status").asText())) throw invalid("goals.status","Unknown goal status");
        }
        var moveIds = new HashSet<String>();
        for(var m:moves) {
            unique(m,moveIds,"goalEntries"); date(m.get("date"),"goalEntries.date");
            if(!goalIds.contains(m.path("goalId").asText()) || !Set.of("spending","elsewhere").contains(m.path("source").asText()))
                throw invalid("goalEntries","Invalid goal reference or source");
            integer(m.get("amount"),-MAX_SAFE,MAX_SAFE,"goalEntries.amount");
        }
        int repayments = 0;
        var loanIds = new HashSet<String>();
        for(var loan:loans) {
            unique(loan,loanIds,"loans"); text(loan,"person",Integer.MAX_VALUE,"loans"); date(loan.get("date"),"loans.date");
            currency(loan,"loans"); integer(loan.get("amount"),0,MAX_SAFE,"loans.amount");integer(loan.get("usd"),0,MAX_SAFE,"loans.usd");
            integer(loan.get("rate"),1,Integer.MAX_VALUE,"loans.rate");
            if(!Set.of("lent","borrowed").contains(loan.path("kind").asText())) throw invalid("loans.kind","Unknown loan direction");
            var ids=new HashSet<String>();
            for (var payment:array(loan,"paybacks",true)) {
                repayments++;unique(payment,ids,"loans.paybacks");date(payment.get("date"),"loans.paybacks.date");
                integer(payment.get("amount"),0,MAX_SAFE,"loans.paybacks.amount");integer(payment.get("usd"),0,MAX_SAFE,"loans.paybacks.usd");
            }
        }
        for (var item:opening) {date(item.get("date"),"startingMoney.date");integer(item.get("amount"),0,MAX_SAFE,"startingMoney.amount");}
        result.put("goals",goals.size());result.put("goalEntries",moves.size());result.put("startingMoney",opening.size());
        result.put("loans",loans.size());result.put("paybacks",repayments);
        return result;
    }
    private static ArrayNode array(JsonNode obj,String key,boolean required) {
        if (!required && !obj.has(key)) return JsonNodeFactory.instance.arrayNode();
        if (!(obj.get(key) instanceof ArrayNode a)) throw invalid(key,"Expected an array");
        return a;
    }
    private static String unique(JsonNode row,Set<String> ids,String p) {
        String id=text(row,"id",Integer.MAX_VALUE,p);
        if(!ids.add(id))throw invalid(p+".id","Duplicate record ID");
        return id;
    }
    private static String text(JsonNode row,String key,int max,String p) {
        var value=row.path(key);
        if(!value.isTextual() || value.textValue().isBlank() || value.textValue().length()>max || value.textValue().indexOf(0)>=0)
            throw invalid(p+"."+key,"Invalid or missing text");
        return value.textValue();
    }
    private static long integer(JsonNode n,long min,long max,String p) {
        if(n==null || !n.isIntegralNumber() || !n.canConvertToLong() || n.longValue()<min || n.longValue()>max)
            throw invalid(p,"Invalid or missing whole number");
        return n.longValue();
    }
    private static LocalDate date(JsonNode n,String p) {
        if(n==null || !n.isTextual() || !n.textValue().matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"))throw invalid(p,"Invalid calendar date");
        try { var d=LocalDate.parse(n.textValue()); if(d.getYear()<1)throw invalid(p,"Invalid calendar date");return d; }
        catch(DateTimeException ex){throw invalid(p,"Invalid calendar date");}
    }
    private static Currency currency(JsonNode row,String p) {
        try{return Currency.valueOf(row.path("currency").asText());}catch(IllegalArgumentException ex){throw invalid(p+".currency","Expected USD or KHR");}
    }
    private static BigDecimal amount(JsonNode row,Currency currency,String p) {
        return BigDecimal.valueOf(integer(row.get("amount"),1,MAX_SAFE,p+".amount"),currency==Currency.USD?2:0);
    }
    private static BusinessException invalid(String p,String message) {
        return new BusinessException(StatusCode.INVALID_BACKUP,new ApiErrorDetail(p,p + ": " + message));
    }
}
