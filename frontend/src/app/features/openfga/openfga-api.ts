import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import {
  CheckFga,
  EstadoOpenFga,
  ExpansaoFga,
  Expandir,
  ListaFga,
  ListarObjetos,
  ListarUsuarios,
  Resultado,
  Tupla,
} from '../../core/api/modelos';

@Service()
export class OpenFgaApi {
  private readonly http = inject(HttpClient);

  estado() {
    return this.http.get<Resultado<EstadoOpenFga>>('/v1/openfga');
  }

  escrever(tupla: Tupla) {
    return this.http.post<Resultado<EstadoOpenFga>>('/v1/openfga/tuplas', tupla);
  }

  remover(tupla: Tupla) {
    return this.http.post<Resultado<EstadoOpenFga>>('/v1/openfga/tuplas/remover', tupla);
  }

  check(tupla: Tupla) {
    return this.http.post<Resultado<CheckFga>>('/v1/openfga/check', tupla);
  }

  listarObjetos(pedido: ListarObjetos) {
    return this.http.post<Resultado<ListaFga>>('/v1/openfga/list-objects', pedido);
  }

  listarUsuarios(pedido: ListarUsuarios) {
    return this.http.post<Resultado<ListaFga>>('/v1/openfga/list-users', pedido);
  }

  expandir(pedido: Expandir) {
    return this.http.post<Resultado<ExpansaoFga>>('/v1/openfga/expand', pedido);
  }
}
