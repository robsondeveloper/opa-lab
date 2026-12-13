# Mascaramento dos decision logs: o OPA apaga estes campos ANTES de enviar o log ao backend.
# O evento chega com "erased": ["/input/senha", ...] dizendo o que foi removido.
# Liga e desliga por data.lab.dados.log.mascarar (gravado pela API, fora das raízes do bundle).
package system.log

mask contains "/input/senha" if data.lab.dados.log.mascarar

mask contains "/input/cartao" if data.lab.dados.log.mascarar

# drop descarta o evento inteiro: as leituras internas do backend (o badge de saúde lê data.lab.config
# a cada poucos segundos; a tela de decisões lê o estado da máscara) não viram decision log.
drop if input.path in {"lab/config", "lab/dados/log/mascarar"}
