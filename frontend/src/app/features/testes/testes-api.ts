import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import {
  ArquivoBundle,
  EstadoBundle,
  Formatacao,
  Resultado,
  ResultadoTestes,
  SaidaProcesso,
} from '../../core/api/modelos';

@Service()
export class TestesApi {
  private readonly http = inject(HttpClient);

  executar() {
    return this.http.post<Resultado<ResultadoTestes>>('/v1/testes/executar', null);
  }

  check() {
    return this.http.post<Resultado<SaidaProcesso>>('/v1/testes/check', null);
  }

  fmt() {
    return this.http.post<Resultado<Formatacao>>('/v1/testes/fmt', null);
  }

  bundle() {
    return this.http.get<Resultado<EstadoBundle>>('/v1/bundle');
  }

  salvar(caminho: string, conteudo: string) {
    return this.http.put<Resultado<ArquivoBundle>>('/v1/bundle/arquivos', { caminho, conteudo });
  }

  restaurar() {
    return this.http.post<Resultado<EstadoBundle>>('/v1/bundle/restaurar', null);
  }
}
