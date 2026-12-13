import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { Console, ConsoleRequest, Resultado } from '../../core/api/modelos';

@Service()
export class ConsoleApi {
  private readonly http = inject(HttpClient);

  executar(pedido: ConsoleRequest) {
    return this.http.post<Resultado<Console>>('/v1/console', pedido);
  }
}
