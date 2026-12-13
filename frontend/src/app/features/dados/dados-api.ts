import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import {
  ArquivoBundle,
  ComparacaoFontes,
  DadosLab,
  Departamentos,
  EstadoBundle,
  Publicacao,
  Resultado,
} from '../../core/api/modelos';

@Service()
export class DadosApi {
  private readonly http = inject(HttpClient);

  dados() {
    return this.http.get<Resultado<DadosLab>>('/v1/dados');
  }

  alterar(usuario: string, departamento: string) {
    return this.http.put<Resultado<Departamentos>>(
      `/v1/dados/departamentos/${encodeURIComponent(usuario)}`,
      { departamento },
    );
  }

  comparar(usuario: string) {
    return this.http.post<Resultado<ComparacaoFontes>>('/v1/dados/comparar', { usuario });
  }

  bundle() {
    return this.http.get<Resultado<EstadoBundle>>('/v1/bundle');
  }

  salvarArquivo(caminho: string, conteudo: string) {
    return this.http.put<Resultado<ArquivoBundle>>('/v1/bundle/arquivos', { caminho, conteudo });
  }

  publicar() {
    return this.http.post<Resultado<Publicacao>>('/v1/bundle/publicar', { modo: 'NORMAL' });
  }
}
