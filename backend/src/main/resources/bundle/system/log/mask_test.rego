package system.log.mask_test

import data.system.log

test_mascara_desligada if {
	count(log.mask) == 0 with data.lab.dados.log.mascarar as false
}

test_mascara_ligada if {
	log.mask == {"/input/senha", "/input/cartao"} with data.lab.dados.log.mascarar as true
}

test_descarta_leitura_interna if {
	log.drop with input as {"path": "lab/config"}
}

test_mantem_decisao_da_loja if {
	not log.drop with input as {"path": "lab/api/decisao"}
}
