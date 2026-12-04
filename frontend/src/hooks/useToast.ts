"use client";
import toast from "react-hot-toast";
export function useToast() {
  return (message: string, type: "success" | "error" | "info" = "info") =>
    type === "info" ? toast(message) : toast[type](message);
}
