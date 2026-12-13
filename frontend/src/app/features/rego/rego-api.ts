import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { AvaliacaoRego, AvaliarRego, PoliticaRego, Resultado } from '../../core/api/modelos';

@Service()
export class RegoApi {
  private readonly http = inject(HttpClient);

  politica() {
    return this.http.get<Resultado<PoliticaRego>>('/v1/rego/politica');
  }

  avaliar(pedido: AvaliarRego) {
    return this.http.post<Resultado<AvaliacaoRego>>('/v1/rego/avaliar', pedido);
  }
}
