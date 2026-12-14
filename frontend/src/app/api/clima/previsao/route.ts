import { repassar } from "@/lib/repasseOpenMeteo";

export async function GET(request: Request) {
  return repassar(request, "https://api.open-meteo.com/v1/forecast");
}
