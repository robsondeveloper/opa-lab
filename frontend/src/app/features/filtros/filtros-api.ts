import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { CompilarFiltro, Filtro, PoliticaFiltros, Resultado } from '../../core/api/modelos';

@Service()
export class FiltrosApi {
  private readonly http = inject(HttpClient);

  politica() {
    return this.http.get<Resultado<PoliticaFiltros>>('/v1/filtros/politica');
  }

  compilar(pedido: CompilarFiltro) {
    return this.http.post<Resultado<Filtro>>('/v1/filtros/compilar', pedido);
  }
}
