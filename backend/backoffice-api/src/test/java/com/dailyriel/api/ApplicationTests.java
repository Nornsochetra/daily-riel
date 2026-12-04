package com.dailyriel.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.dailyriel.common.security.JwtTokenProvider;
import java.nio.file.*;
import java.security.KeyPairGenerator;
import java.util.Base64;
import java.util.Map;
import java.util.List;
import java.util.HashSet;
import java.util.HashMap;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Exercises the shared configuration and the authentication contract from the project plan. */
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class ApplicationTests {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired PasswordEncoder passwords;
    @Autowired ObjectMapper json;
    @Autowired JwtTokenProvider tokens;
    @Autowired com.dailyriel.api.dashboard.service.DashboardService dashboards;

    @Test
    void dashboard_matchesDecemberExampleAndResetsOnPayday() throws Exception {
        var email = "budget@example.test";
        var auth = "Bearer " + tokens.access(email);
        db.update("insert into users(email,password_hash,display_name,created_at,updated_at) values(?,?,?,now(),now())",
                email,"unused","Budget tester");
        byte[] file = new org.springframework.core.io.ClassPathResource("backups/december-budget.json").getContentAsByteArray();
        var preview = upload(auth,file,null).andExpect(status().isOk()).andReturn().getResponse();
        upload(auth,file,json.readTree(preview.getContentAsByteArray()).at("/data/previewId").asText()).andExpect(status().isOk());
        var day = java.time.LocalDate.of(2026,12,8);
        var report = dashboards.snapshot(email,day);
        var p = report.period();
        org.junit.jupiter.api.Assertions.assertEquals(List.of("20000","7500","12500","4000","8500","772","30800"),
                List.of(report.month().incomeCents(),report.month().expenseCents(),report.month().balanceCents(),
                        p.savedCents(),p.remainingCents(),p.leftTodayCents(),p.approxKhr()));
        org.junit.jupiter.api.Assertions.assertEquals(11,p.daysLeft());
        var ot = new com.dailyriel.api.dashboard.payload.EntryPreview(com.dailyriel.common.domain.Category.Kind.INCOME,null,
                day,new java.math.BigDecimal("30"),com.dailyriel.common.domain.MoneyEntry.Currency.USD);
        org.junit.jupiter.api.Assertions.assertEquals("1045",dashboards.preview(email,ot,day).afterCents());
        var coffee = new com.dailyriel.api.dashboard.payload.EntryPreview(com.dailyriel.common.domain.Category.Kind.EXPENSE,null,
                day,new java.math.BigDecimal("6000"),com.dailyriel.common.domain.MoneyEntry.Currency.KHR);
        org.junit.jupiter.api.Assertions.assertEquals("622",dashboards.preview(email,coffee,day).afterCents());
        org.junit.jupiter.api.Assertions.assertEquals("-5108",dashboards.snapshot(email,day.withDayOfMonth(5)).period().leftTodayCents());
        org.junit.jupiter.api.Assertions.assertEquals(List.of("1142","750","758","772"),report.days().stream().map(d->d.limitCents()).toList());
        org.junit.jupiter.api.Assertions.assertEquals(List.of("6250","650","600","0"),report.days().stream().map(d->d.spentCents()).toList());
        var reset = dashboards.snapshot(email,day.withDayOfMonth(19));
        org.junit.jupiter.api.Assertions.assertTrue(reset.paydayReminder());
        org.junit.jupiter.api.Assertions.assertEquals("0",reset.period().limitCents());
        org.junit.jupiter.api.Assertions.assertEquals(java.time.LocalDate.of(2027,1,5),reset.period().nextPayday());
        org.junit.jupiter.api.Assertions.assertEquals(17,reset.period().daysLeft());
        var amended=(com.fasterxml.jackson.databind.node.ObjectNode) json.readTree(file);
        var data=(com.fasterxml.jackson.databind.node.ObjectNode)amended.get("data");
        data.withArray("expenses").addObject().put("id","coffee8").put("category","Coffee/Drinks").put("date",day.toString())
                .put("currency","KHR").put("amount",6000).put("usd",150).put("rate",4000).put("note","Coffee");
        var loan=data.withArray("loans").addObject().put("id","loan").put("person","Sokha").put("date",day.toString())
                .put("currency","USD").put("amount",1000).put("usd",1000).put("rate",4000).put("kind","lent");
        loan.putArray("paybacks").addObject().put("id","pay").put("date",day.plusDays(1).toString()).put("amount",1000).put("usd",1000);
        data.withArray("goalEntries").addObject().put("id","else").put("goalId","moto").put("date",day.toString())
                .put("source","elsewhere").put("amount",3000);
        data.withArray("startingMoney").addObject().put("date","2026-12-03").put("amount",3000);
        file=json.writeValueAsBytes(amended);
        preview=upload(auth,file,null).andReturn().getResponse();
        upload(auth,file,json.readTree(preview.getContentAsByteArray()).at("/data/previewId").asText()).andExpect(status().isOk());
        var updated=dashboards.snapshot(email,day);
        org.junit.jupiter.api.Assertions.assertEquals("681",updated.period().limitCents());
        org.junit.jupiter.api.Assertions.assertEquals("531",updated.period().leftTodayCents());
        org.junit.jupiter.api.Assertions.assertEquals("0",dashboards.snapshot(email,day.plusDays(1)).period().netLoanCents());
        org.junit.jupiter.api.Assertions.assertEquals("1500",dashboards.snapshot(email,day.withDayOfMonth(3)).period().leftTodayCents());
        // Move today's Coffee into the previous period. The preview removes today's spending.
        var coffeeId = db.queryForObject("select id from expenses where spent_on=? and user_id=(select id from users where email=?)",
                Long.class, day, email);
        var moveCoffee = new com.dailyriel.api.dashboard.payload.EntryPreview(com.dailyriel.common.domain.Category.Kind.EXPENSE,
                coffeeId, day.withDayOfMonth(4), new java.math.BigDecimal("6000"), com.dailyriel.common.domain.MoneyEntry.Currency.KHR);
        org.junit.jupiter.api.Assertions.assertEquals("681", dashboards.preview(email,moveCoffee,day).afterCents());
        org.junit.jupiter.api.Assertions.assertEquals("531", dashboards.snapshot(email,day).period().leftTodayCents());

        var today=com.dailyriel.common.utils.DateTimeUtils.todayInCambodia();
        var before=dashboards.snapshot(email,today);
        putJson("/api/v1/periods/current/starting-money",auth,Map.of("amountCents",3050,"date",today.toString())).andExpect(status().isOk());
        var after=dashboards.snapshot(email,today);
        org.junit.jupiter.api.Assertions.assertEquals(new java.math.BigInteger(before.period().poolCents()).add(java.math.BigInteger.valueOf(3050)).toString(),
                after.period().poolCents());
        org.junit.jupiter.api.Assertions.assertEquals(before.month(),after.month());
        putJson("/api/v1/periods/current/starting-money",auth,Map.of("amountCents",0,"date",today.toString())).andExpect(status().isOk());
        mvc.perform(get("/api/v1/periods/current").header("Authorization",auth)).andExpect(jsonPath("$.data.manualOpeningTodayCents").value("0"));
        mvc.perform(get("/api/v1/dashboard")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/dashboard").header("Authorization",auth)).andExpect(status().isOk()).andExpect(jsonPath("$.data.date").value(today.toString()));
    }

    private ResultActions upload(String owner, byte[] file, String ticket) throws Exception {
        var request = multipart(ticket == null ? "/api/v1/backup/preview" : "/api/v1/backup")
                .file("file", file).header("Authorization",owner);
        if(ticket != null) request.param("previewId",ticket);
        return mvc.perform(request);
    }

    @Test
    void backup_previewsAndAtomicallyReplacesOnlyTheConfirmedAccount() throws Exception {
        String email = "restore@example.test", otherEmail = "other-restore@example.test";
        String owner = "Bearer " + tokens.access(email), other = "Bearer " + tokens.access(otherEmail);
        for (var account : List.of(email,otherEmail)) {
            db.update("insert into users(email,password_hash,display_name,created_at,updated_at) values(?,?,?,now(),now())",
                    account,"unused","Restore tester");
            var bearer = "Bearer " + tokens.access(account);
            putJson("/api/v1/settings",bearer,Map.of("paydayDays",List.of(7,21),"salaryPresetCents",32100,"manualKhrPerUsd",4100))
                    .andExpect(status().isOk());
            mvc.perform(post("/api/v1/incomes/salary").header("Authorization",bearer).contentType(MediaType.APPLICATION_JSON)
                    .content("{}")).andExpect(status().isCreated());
        }
        byte[] file = new org.springframework.core.io.ClassPathResource("backups/prototype-v4.json").getContentAsByteArray();
        var preview = upload(owner,file,null).andExpect(status().isOk()).andExpect(jsonPath("$.data.incoming.incomes").value(2))
                .andExpect(jsonPath("$.data.existing.incomes").value(1)).andExpect(jsonPath("$.data.deferred.paybacks").value(1))
                .andExpect(jsonPath("$.data.incomeUsdCents").value("30000")).andReturn().getResponse();
        var ticket = json.readTree(preview.getContentAsByteArray()).at("/data/previewId").asText();
        mvc.perform(get("/api/v1/backup/source").header("Authorization",owner)).andExpect(status().isNotFound());
        upload(other,file,ticket).andExpect(status().isConflict());
        upload(owner,"{}".getBytes(),ticket).andExpect(status().isConflict());
        mvc.perform(post("/api/v1/incomes/salary").header("Authorization",owner).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isCreated());
        upload(owner,file,ticket).andExpect(status().isConflict());
        var retry = upload(owner,file,null).andExpect(jsonPath("$.data.existing.incomes").value(2)).andReturn().getResponse();
        ticket=json.readTree(retry.getContentAsByteArray()).at("/data/previewId").asText();
        upload(owner,file,ticket).andExpect(status().isOk());
        upload(owner,file,ticket).andExpect(status().isOk());
        mvc.perform(get("/api/v1/incomes").param("month","2025-12").header("Authorization",owner))
                .andExpect(jsonPath("$.data.totalUsdCents").value("30000")).andExpect(jsonPath("$.data.entries.length()").value(2));
        mvc.perform(get("/api/v1/expenses").param("month","2025-12").header("Authorization",owner))
                .andExpect(jsonPath("$.data.totalUsdCents").value("150")).andExpect(jsonPath("$.data.entries[0].khrPerUsd").value(4000));
        mvc.perform(get("/api/v1/settings").header("Authorization",owner)).andExpect(jsonPath("$.data.manualKhrPerUsd").value(5000));
        mvc.perform(get("/api/v1/favourites").header("Authorization",owner)).andExpect(jsonPath("$.data[1].amount").value("3.25"));
        mvc.perform(get("/api/v1/backup/source").header("Authorization",owner)).andExpect(content().bytes(file));
        mvc.perform(get("/api/v1/backup/source").header("Authorization",other)).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/incomes").header("Authorization",other)).andExpect(jsonPath("$.data.totalUsdCents").value("32100"));
        var data=(com.fasterxml.jackson.databind.node.ObjectNode)json.readTree(file);
        var state=(com.fasterxml.jackson.databind.node.ObjectNode)data.get("data");
        state.put("schemaVersion",5);
        upload(owner,json.writeValueAsBytes(data),null).andExpect(status().isBadRequest()).andExpect(jsonPath("$.status.code").value("NEWER_BACKUP"));
        state.put("schemaVersion",4); state.withArray("expenses").addObject().put("date","invalid");
        upload(owner,json.writeValueAsBytes(data),null).andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.details[0].field").exists());
        mvc.perform(get("/api/v1/backup/source").header("Authorization",owner)).andExpect(content().bytes(file));

        state.put("schemaVersion",3); state.withArray("expenses").removeAll();
        state.putArray("periods").addObject().put("id","p").put("start","2025-12-05").put("end","2025-12-18")
                .put("salary",20000).put("bills",2500).put("opening",1500);
        state.putArray("bills").addObject().put("payday","FIRST").put("name","Family support").put("amount",2500);
        upload(owner,json.writeValueAsBytes(data),null).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.incomeUsdCents").value("50000")).andExpect(jsonPath("$.data.expenseUsdCents").value("2500"))
                .andExpect(jsonPath("$.data.legacy.periods").value(1)).andExpect(jsonPath("$.data.deferred.startingMoney").value(2));
    }

    @Test
    void expenses_snapshotFavouritesAndRespectOwnerAndUndo() throws Exception {
        String email = "expense@example.test", otherEmail = "other-expense@example.test";
        String owner = "Bearer " + tokens.access(email), other = "Bearer " + tokens.access(otherEmail);
        for (var address : List.of(email, otherEmail)) {
            db.update("insert into users(email,password_hash,display_name,created_at,updated_at) values(?,?,?,now(),now())",
                    address, "unused", "Expense tester");
        }
        String favs = "/api/v1/favourites", expenses = "/api/v1/expenses";
        mvc.perform(get(expenses)).andExpect(status().isUnauthorized());
        var seeded = mvc.perform(get(favs).header("Authorization", owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1)).andReturn().getResponse();
        var coffee = json.readTree(seeded.getContentAsByteArray()).at("/data/0");
        long favId = coffee.get("id").asLong(), catId = coffee.get("categoryId").asLong();
        var settings = new HashMap<String,Object>(Map.of("paydayDays", List.of(5,19), "salaryPresetCents", 20000, "manualKhrPerUsd", 4000));
        for (var token : List.of(owner, other)) putJson("/api/v1/settings", token, settings).andExpect(status().isOk());
        var quick = expenses + "/from-favourite/" + favId;
        var body = json.writeValueAsBytes(Map.of("requestId", java.util.UUID.randomUUID()));
        mvc.perform(post(quick).header("Authorization", other).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNotFound());
        var recorded = mvc.perform(post(quick).header("Authorization", owner).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.amountUsdCents").value("150")).andReturn().getResponse();
        long id = json.readTree(recorded.getContentAsByteArray()).at("/data/id").asLong();
        mvc.perform(post(quick).header("Authorization", owner).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(jsonPath("$.data.id").value(id));
        mvc.perform(get(expenses).header("Authorization", owner)).andExpect(jsonPath("$.data.todayUsdCents").value("150"))
                .andExpect(jsonPath("$.data.totalUsdCents").value("150")).andExpect(jsonPath("$.data.entries.length()").value(1));
        putJson(favs + "/order", other, Map.of("ids",List.of(favId))).andExpect(status().isConflict());
        putJson(favs + "/" + favId, owner, Map.of("categoryId",catId,"amount","8000","name","Latte","currency","KHR"))
                .andExpect(status().isOk());
        settings.put("manualKhrPerUsd", 5000);
        putJson("/api/v1/settings", owner, settings).andExpect(status().isOk());
        mvc.perform(delete(favs + "/" + favId).header("Authorization", owner)).andExpect(status().isOk());
        mvc.perform(get(favs).header("Authorization", owner)).andExpect(jsonPath("$.data").isEmpty());
        mvc.perform(get(expenses).header("Authorization", owner)).andExpect(jsonPath("$.data.entries[0].note").value("Coffee"))
                .andExpect(jsonPath("$.data.entries[0].khrPerUsd").value(4000));
        var item = expenses + "/" + id;
        mvc.perform(delete(item).header("Authorization", other)).andExpect(status().isNotFound());
        mvc.perform(get(expenses).header("Authorization", other)).andExpect(jsonPath("$.data.entries").isEmpty());
        var edit = new HashMap<String,Object>(Map.of("spentOn","2020-02-29","categoryId",catId,"amount","60","currency","KHR","favouriteId",favId));
        putJson(item, owner, edit).andExpect(status().isOk()).andExpect(jsonPath("$.data.amountUsdCents").value("2"));
        edit.put("amount","60.1");
        putJson(item, owner, edit).andExpect(status().isBadRequest());
        mvc.perform(get(expenses).param("month","2020-02").header("Authorization", owner))
                .andExpect(jsonPath("$.data.todayUsdCents").value("0")).andExpect(jsonPath("$.data.byCategory[0].totalUsdCents").value("2"));
        mvc.perform(delete(item).header("Authorization", owner)).andExpect(status().isOk());
        mvc.perform(get(expenses).param("month","2020-02").header("Authorization", owner)).andExpect(jsonPath("$.data.entries").isEmpty());
        mvc.perform(post(item + "/restore").header("Authorization", owner)).andExpect(jsonPath("$.data.khrPerUsd").value(4000));
    }

    @Test
    void income_keepsOriginalRateAndIsolatesMonthlyTotalsAndMutations() throws Exception {
        var path = "/api/v1/incomes";
        var first = "Bearer " + tokens.access("income@example.test");
        var other = "Bearer " + tokens.access("other-income@example.test");
        for (var email : List.of("income@example.test", "other-income@example.test")) {
            db.update("insert into users(email,password_hash,display_name,created_at,updated_at) values(?,?,?,now(),now())",
                    email, "unused", "Income tester");
        }
        var settings = new HashMap<String,Object>(Map.of("paydayDays", List.of(5,19), "salaryPresetCents", 32125, "manualKhrPerUsd", 4000));
        mvc.perform(post(path + "/salary").header("Authorization", first).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isConflict());
        for (var token : List.of(first, other)) putJson("/api/v1/settings", token, settings).andExpect(status().isOk());
        long category = db.queryForObject("select c.id from categories c join users u on u.id=c.user_id where u.email=? and c.name='Bonus'",
                Long.class, "income@example.test");
        var body = new HashMap<String,Object>(Map.of("receivedOn","2020-02-29", "categoryId",category,
                "amount","400000", "currency","KHR", "note","", "requestId",java.util.UUID.randomUUID()));
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        var result = mvc.perform(post(path).header("Authorization", first).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(body))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.amountUsdCents").value("10000")).andReturn().getResponse();
        long id = json.readTree(result.getContentAsByteArray()).at("/data/id").asLong();
        mvc.perform(post(path).header("Authorization", first).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(body))).andExpect(jsonPath("$.data.id").value(id));
        settings.put("manualKhrPerUsd", 5000);
        putJson("/api/v1/settings", first, settings).andExpect(status().isOk());
        mvc.perform(get(path).param("month","2020-02").header("Authorization",first))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalUsdCents").value("10000"))
                .andExpect(jsonPath("$.data.byCategory[0].percent").value(100)).andExpect(jsonPath("$.data.entries.length()").value(1));
        var item = path + "/" + id;
        putJson(item, other, body).andExpect(status().isNotFound());
        mvc.perform(delete(item).header("Authorization",other)).andExpect(status().isNotFound());
        mvc.perform(post(item + "/restore").header("Authorization",other)).andExpect(status().isNotFound());
        mvc.perform(post(path).header("Authorization",other).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(body))).andExpect(status().isBadRequest());
        mvc.perform(get(path).param("month","2020-02").header("Authorization",other)).andExpect(jsonPath("$.data.entries").isEmpty());
        body.put("amount","100.25");
        putJson(item, first, body).andExpect(status().isBadRequest());
        body.put("amount","60"); // 1.5 US cents at the original rate, rounded to 2.
        body.put("receivedOn","2020-03-01");
        putJson(item, first, body).andExpect(status().isOk()).andExpect(jsonPath("$.data.amountUsdCents").value("2"))
                .andExpect(jsonPath("$.data.khrPerUsd").value(4000));
        mvc.perform(get(path).param("month","2020-02").header("Authorization",first)).andExpect(jsonPath("$.data.totalUsdCents").value("0"));
        mvc.perform(delete(item).header("Authorization",first)).andExpect(status().isOk());
        mvc.perform(get(path).param("month","2020-03").header("Authorization",first)).andExpect(jsonPath("$.data.entries").isEmpty());
        mvc.perform(post(item + "/restore").header("Authorization",first)).andExpect(jsonPath("$.data.khrPerUsd").value(4000));
        mvc.perform(post(path + "/salary").header("Authorization", first).contentType(MediaType.APPLICATION_JSON)
                .content("{}")).andExpect(status().isCreated()).andExpect(jsonPath("$.data.categoryName").value("Salary"))
                .andExpect(jsonPath("$.data.amountUsdCents").value("32125")).andExpect(jsonPath("$.data.khrPerUsd").value(5000));
    }

    ResultActions putJson(String path, String authorization, Object body) throws Exception {
        return mvc.perform(put(path).header("Authorization", authorization).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(body)));
    }

    @Test
    void setup_initializesEachAccountOnceAndPersistsOnlyValidSettings() throws Exception {
        for (String email : List.of("first@example.test", "second@example.test")) {
            db.update("insert into users(email,password_hash,display_name,created_at,updated_at) values(?,?,?,now(),now())",
                    email, "unused", "Setup tester");
        }
        var first = "Bearer " + tokens.access("first@example.test");
        var second = "Bearer " + tokens.access("second@example.test");
        var settings = "/api/v1/settings";
        var categories = "/api/v1/categories";
        mvc.perform(get(settings)).andExpect(status().isUnauthorized());
        mvc.perform(get(categories)).andExpect(status().isUnauthorized());
        var firstList = mvc.perform(get(categories).header("Authorization", first)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(14)).andReturn().getResponse();
        var secondList = mvc.perform(get(categories).header("Authorization", second)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(14)).andReturn().getResponse();
        var firstIds = new HashSet<Long>();
        json.readTree(firstList.getContentAsByteArray()).get("data").forEach(row -> firstIds.add(row.get("id").asLong()));
        json.readTree(secondList.getContentAsByteArray()).get("data").forEach(row ->
                org.junit.jupiter.api.Assertions.assertFalse(firstIds.contains(row.get("id").asLong())));

        var changes = Map.of("paydayDays", List.of(23, 8), "salaryPresetCents", 37525, "manualKhrPerUsd", 4050);
        mvc.perform(put(settings).header("Authorization", first).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(changes)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.paydayDays[0]").value(8));
        for (var invalid : List.of(Map.of("paydayDays", List.of(5, 5)), Map.of("paydayDays", List.of(2, 29)),
                Map.of("salaryPresetCents", 0), Map.of("manualKhrPerUsd", 4000.5))) {
            var body = new HashMap<String, Object>(changes);
            body.putAll(invalid);
            mvc.perform(put(settings).header("Authorization", first).contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsBytes(body))).andExpect(status().isBadRequest());
        }
        mvc.perform(get(settings).header("Authorization", first)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.paydayDays[1]").value(23)).andExpect(jsonPath("$.data.salaryPresetCents").value(37525))
                .andExpect(jsonPath("$.data.manualKhrPerUsd").value(4050));
        mvc.perform(get(settings).header("Authorization", second)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.paydayDays[0]").value(5)).andExpect(jsonPath("$.data.salaryPresetCents").value(20000))
                .andExpect(jsonPath("$.data.manualKhrPerUsd").doesNotExist());
        mvc.perform(get(categories).header("Authorization", first)).andExpect(jsonPath("$.data.length()").value(14));
    }

    @DynamicPropertySource
    static void keys(DynamicPropertyRegistry properties) throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        var pair = generator.generateKeyPair();
        var dir = Files.createTempDirectory("daily-riel-test-keys");
        dir.toFile().deleteOnExit();
        properties.add("rsa.private-key", writeKey(dir, "PRIVATE KEY", pair.getPrivate().getEncoded())::toString);
        properties.add("rsa.public-key", writeKey(dir, "PUBLIC KEY", pair.getPublic().getEncoded())::toString);
    }

    static java.net.URI writeKey(Path dir, String label, byte[] bytes) throws Exception {
        var path = dir.resolve(label.replace(' ', '-') + ".pem");
        Files.writeString(path, "-----BEGIN " + label + "-----\n" + Base64.getEncoder().encodeToString(bytes)
                + "\n-----END " + label + "-----\n");
        path.toFile().deleteOnExit();
        return path.toUri();
    }

    ResultActions postJson(String path, Object body) throws Exception {
        return mvc.perform(post("/api/v1/auth/" + path).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(body)));
    }

    @Test
    void me_missingBearer_returnsTracedUnauthorizedEnvelope() throws Exception {
        mvc.perform(get("/api/v1/auth/me").header("X-Request-Id", "test-request"))
                .andExpect(status().isUnauthorized()).andExpect(header().string("X-Request-Id", "test-request"))
                .andExpect(jsonPath("$.status.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.common.apiId").value("AUTH-0300"))
                .andExpect(jsonPath("$.common.requestId").value("test-request"));
    }

    @Test
    void login_validUser_rotatesAndRevokesRefreshToken() throws Exception {
        var email = "owner@example.test";
        var password = "test-password";
        db.update("insert into users(email,password_hash,display_name,created_at,updated_at) values(?,?,?,now(),now())",
                email, passwords.encode(password), "Owner");
        postJson("login", Map.of("email", email, "password", "wrong")).andExpect(status().isUnauthorized());
        postJson("login", Map.of("email", "", "password", "")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.details").isArray());
        var login = postJson("login", Map.of("email", email, "password", password)).andExpect(status().isOk())
                .andExpect(jsonPath("$.common.apiId").value("AUTH-0100")).andReturn().getResponse();
        var tokens = json.readTree(login.getContentAsByteArray()).get("data");
        String access = tokens.get("accessToken").asText(), refresh = tokens.get("refreshToken").asText();

        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.email").value(email));
        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + refresh))
                .andExpect(status().isUnauthorized());
        postJson("refresh", Map.of("refreshToken", access)).andExpect(status().isUnauthorized());
        var rotated = postJson("refresh", Map.of("refreshToken", refresh)).andExpect(status().isOk())
                .andReturn().getResponse();
        var nextRefresh = json.readTree(rotated.getContentAsByteArray()).at("/data/refreshToken").asText();
        postJson("refresh", Map.of("refreshToken", refresh)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/logout").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").isMap());
        postJson("refresh", Map.of("refreshToken", nextRefresh)).andExpect(status().isUnauthorized());
    }
}
