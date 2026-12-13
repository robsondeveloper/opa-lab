import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import {
  ArquivoBundle,
  AvaliacaoBundle,
  EstadoBundle,
  ModoPublicacao,
  Publicacao,
  Resultado,
  StatusBundle,
} from '../../core/api/modelos';

@Service()
export class BundlesApi {
  private readonly http = inject(HttpClient);

  estado() {
    return this.http.get<Resultado<EstadoBundle>>('/v1/bundle');
  }

  status() {
    return this.http.get<Resultado<StatusBundle>>('/v1/bundle/status');
  }

  salvar(caminho: string, conteudo: string) {
    return this.http.put<Resultado<ArquivoBundle>>('/v1/bundle/arquivos', { caminho, conteudo });
  }

  restaurar() {
    return this.http.post<Resultado<EstadoBundle>>('/v1/bundle/restaurar', null);
  }

  publicar(modo: ModoPublicacao) {
    return this.http.post<Resultado<Publicacao>>('/v1/bundle/publicar', { modo });
  }

  avaliar(input: unknown) {
    return this.http.post<Resultado<AvaliacaoBundle>>('/v1/bundle/avaliar', { input });
  }
}
