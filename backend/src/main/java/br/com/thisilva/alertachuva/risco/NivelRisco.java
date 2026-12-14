package br.com.thisilva.alertachuva.risco;

public enum NivelRisco {

	NORMAL("Normal"), ATENCAO("Atenção"), ALERTA("Alerta"), ALERTA_MAXIMO("Alerta máximo");

	private final String rotulo;

	NivelRisco(String rotulo) {
		this.rotulo = rotulo;
	}

	public String rotulo() {
		return rotulo;
	}

	public static NivelRisco maior(NivelRisco a, NivelRisco b) {
		return a.ordinal() >= b.ordinal() ? a : b;
	}

}
