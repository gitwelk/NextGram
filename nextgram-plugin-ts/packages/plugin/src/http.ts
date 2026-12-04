import type { HttpRequest, HttpResponse } from "./value-objects.js";

export interface Http {
  request(request: HttpRequest): Promise<HttpResponse>;
}
