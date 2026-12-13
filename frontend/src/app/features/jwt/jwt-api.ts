import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import {
  AvaliarJwt,
  ChavesEmissor,
  DecisaoJwt,
  EmitirToken,
  Resultado,
  TokenEmitido,
} from '../../core/api/modelos';

@Service()
export class JwtApi {
  private readonly http = inject(HttpClient);

  chaves() {
    return this.http.get<Resultado<ChavesEmissor>>('/v1/emissor/chaves');
  }

  emitir(pedido: EmitirToken) {
    return this.http.post<Resultado<TokenEmitido>>('/v1/emissor/tokens', pedido);
  }

  rotacionar() {
    return this.http.post<Resultado<ChavesEmissor>>('/v1/emissor/chaves/rotacionar', null);
  }

  avaliar(pedido: AvaliarJwt) {
    return this.http.post<Resultado<DecisaoJwt>>('/v1/jwt/avaliar', pedido);
  }
}
