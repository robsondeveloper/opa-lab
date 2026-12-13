import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { DecidirApi, DecisaoApi, Decisoes, Mascaramento, Resultado } from '../../core/api/modelos';

@Service()
export class DecisoesApi {
  private readonly http = inject(HttpClient);

  listar() {
    return this.http.get<Resultado<Decisoes>>('/v1/decisoes');
  }

  mascarar(ativo: boolean) {
    return this.http.put<Resultado<Mascaramento>>('/v1/decisoes/mascaramento', { ativo });
  }

  decidir(pedido: DecidirApi) {
    return this.http.post<Resultado<DecisaoApi>>('/v1/api/decisao', pedido);
  }
}
