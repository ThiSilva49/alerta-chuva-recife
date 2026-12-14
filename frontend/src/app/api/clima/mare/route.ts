import { repassar } from "@/lib/repasseOpenMeteo";

export async function GET(request: Request) {
  return repassar(request, "https://marine-api.open-meteo.com/v1/marine");
}
