"use client";
import { useState, type FormEvent } from "react";
import { ArrowRight, Eye, EyeOff } from "lucide-react";
import { Button } from "@/components/ui/Button";
import { Card } from "@/components/ui/Card";
import { Input } from "@/components/ui/Input";
import { useAuth } from "@/hooks/useAuth";
import { useToast } from "@/hooks/useToast";
import { useT } from "@/i18n/useT";
import {
  getApiErrorMessage,
  getFieldErrors,
  isInvalidLogin,
} from "@/lib/apiError";
export function LoginForm() {
  const t = useT();
  const toast = useToast();
  const { signIn, signingIn } = useAuth();
  const [visible, setVisible] = useState(false);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [invalid, setInvalid] = useState(false);
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (signingIn) return;
    const fields = new FormData(event.currentTarget);
    setErrors({});
    setInvalid(false);
    try {
      await signIn({
        email: String(fields.get("email")).trim(),
        password: String(fields.get("password")),
      });
    } catch (error) {
      if (isInvalidLogin(error)) {
        setInvalid(true);
        return;
      }
      const validation = getFieldErrors(error);
      setErrors(validation);
      if (!Object.keys(validation).length)
        toast(getApiErrorMessage(error, t("common.error")), "error");
    }
  }
  return (
    <Card className="w-full max-w-md border-t-4 border-t-primary-600 sm:p-9">
      <h1 className="text-3xl font-semibold tracking-tight">
        {t("login.title")}
      </h1>
      <p className="mt-2 text-sm leading-6 text-slate-600">{t("login.hint")}</p>
      <form onSubmit={submit} className="mt-8 space-y-5">
        <div>
          <label htmlFor="email" className="field-label">
            {t("login.email")}
          </label>
          <Input
            id="email"
            name="email"
            type="email"
            autoComplete="username"
            autoCapitalize="none"
            required
            aria-invalid={!!errors.email}
            aria-describedby={errors.email ? "email-error" : undefined}
          />
          {errors.email && (
            <p className="field-error" id="email-error">
              {errors.email}
            </p>
          )}
        </div>
        <div>
          <label htmlFor="password" className="field-label">
            {t("login.password")}
          </label>
          <div className="relative">
            <Input
              id="password"
              name="password"
              type={visible ? "text" : "password"}
              autoComplete="current-password"
              required
              className="pr-12"
              aria-invalid={!!errors.password}
              aria-describedby={errors.password ? "password-error" : undefined}
            />
            <button
              type="button"
              onClick={() => setVisible(!visible)}
              aria-label={t(visible ? "login.hide" : "login.show")}
              className="absolute right-1 top-1 grid size-10 place-items-center rounded-md text-slate-500 hover:text-primary-700"
            >
              {visible ? <EyeOff size={18} /> : <Eye size={18} />}
            </button>
          </div>
          {errors.password && (
            <p className="field-error" id="password-error">
              {errors.password}
            </p>
          )}
        </div>
        {invalid && (
          <p role="alert" className="field-error">
            {t("login.invalid")}
          </p>
        )}
        <Button type="submit" className="h-12 w-full" loading={signingIn}>
          {t("login.submit")}
          {!signingIn && <ArrowRight size={17} aria-hidden />}
        </Button>
      </form>
    </Card>
  );
}
