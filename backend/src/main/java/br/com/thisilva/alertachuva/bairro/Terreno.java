package br.com.thisilva.alertachuva.bairro;

/** Tipo de terreno predominante do bairro: define qual risco pesa mais. */
public enum Terreno {
	/** Área baixa, perto de rio ou canal: risco maior de alagamento. */
	PLANICIE,
	/** Morro ou encosta: risco de deslizamento. */
	MORRO,
	/** Beira-mar: alagamento piora com a maré alta. */
	ORLA
}
