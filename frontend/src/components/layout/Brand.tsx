import Image from "next/image";
import { appName, withBasePath } from "@/lib/utils";
export function Brand() {
  return (
    <span className="inline-flex items-center gap-2.5 whitespace-nowrap text-xl font-bold tracking-tight text-primary-900">
      <Image
        src={withBasePath("/daily-riel.svg")}
        alt=""
        width={36}
        height={36}
        unoptimized
      />
      {appName}
    </span>
  );
}
