import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { CenarioApi, DecidirApi, DecisaoApi, Resultado } from '../../core/api/modelos';

@Service()
export class ApiApi {
  private readonly http = inject(HttpClient);

  cenario() {
    return this.http.get<Resultado<CenarioApi>>('/v1/api/cenario');
  }

  decidir(pedido: DecidirApi) {
    return this.http.post<Resultado<DecisaoApi>>('/v1/api/decisao', pedido);
  }
}
