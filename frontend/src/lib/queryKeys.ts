export const dashboardKeys = {
  all: (sessionId: string) => ["dashboard", sessionId] as const,
};

export const authKeys = {
  all: ["auth"] as const,
  me: (sessionId: string | undefined) => ["auth", "me", sessionId] as const,
};

export const backupKeys = {
  status: (sessionId: string) => ["backup", sessionId] as const,
};

export const setupKeys = {
  settings: (sessionId: string) => ["settings", sessionId] as const,
  categories: (sessionId: string) => ["categories", sessionId] as const,
};

export const incomeKeys = {
  all: (sessionId: string) => ["income", sessionId] as const,
  month: (sessionId: string, month: string) =>
    [...incomeKeys.all(sessionId), month] as const,
};

export const expenseKeys = {
  all: (sessionId: string) => ["expenses", sessionId] as const,
  month: (sessionId: string, month: string) =>
    [...expenseKeys.all(sessionId), month] as const,
  favourites: (sessionId: string) => ["favourites", sessionId] as const,
};
