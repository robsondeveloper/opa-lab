import { DestroyRef, Service, inject, signal } from '@angular/core';
import { TerminalStore } from '../terminal/terminal-store';
import { DecisaoRecebida, EventoOpa, StatusBundle } from './modelos';

const URL_EVENTOS = '/v1/opa/eventos';
const LIMITE_DECISOES = 200;

/**
 * Assina o fluxo SSE do backend com o que o OPA envia sozinho: downloads de bundle, lotes de decision
 * logs e status. Cada evento que traz uma chamada vai para o terminal (alvo EVENTO), mesmo sem ação
 * na tela. Uma conexão só, aberta pelo shell do app; o EventSource reconecta sozinho.
 */
@Service()
export class EventosOpa {
  private readonly terminal = inject(TerminalStore);

  readonly conectado = signal(false);
  /** Decisões recebidas desde que a página abriu (mais recentes primeiro). */
  readonly decisoes = signal<DecisaoRecebida[]>([]);
  readonly ultimoStatus = signal<StatusBundle | null>(null);
  /** Último evento de bundle ("o OPA baixou r3", "304: nada mudou"…). */
  readonly ultimoBundle = signal<EventoOpa | null>(null);

  constructor() {
    if (typeof EventSource === 'undefined') return;
    const fonte = new EventSource(URL_EVENTOS);
    fonte.onopen = () => this.conectado.set(true);
    fonte.onerror = () => this.conectado.set(false);
    fonte.onmessage = (mensagem: MessageEvent<string>) => {
      try {
        this.receber(JSON.parse(mensagem.data) as EventoOpa);
      } catch {
        // mensagem malformada: ignora (o próximo evento chega normalmente)
      }
    };
    inject(DestroyRef).onDestroy(() => fonte.close());
  }

  receber(evento: EventoOpa): void {
    if (evento.tipo === 'PING') return;
    if (evento.decisoes?.length) {
      const novas = [...evento.decisoes].reverse();
      this.decisoes.update((atuais) => [...novas, ...atuais].slice(0, LIMITE_DECISOES));
    }
    if (evento.status) this.ultimoStatus.set(evento.status);
    if (evento.tipo === 'BUNDLE') this.ultimoBundle.set(evento);
    if (evento.chamada) {
      this.terminal.registrar({
        metodo: 'SSE',
        url: `${URL_EVENTOS} · ${evento.resumo}`,
        status: evento.statusHttp,
        chamadas: [evento.chamada],
        duracaoMs: null,
        erro: null,
      });
    }
  }
}
