package br.com.thisilva.alertachuva.risco;

import java.time.OffsetDateTime;

import br.com.thisilva.alertachuva.bairro.Bairro;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/** Uma avaliação de risco de um bairro num momento. Guardamos todas para ter histórico. */
@Entity
public class Avaliacao {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "bairro_id")
	private Bairro bairro;

	@Column(name = "calculado_em", nullable = false)
	private OffsetDateTime calculadoEm;

	@Enumerated(EnumType.STRING)
	private NivelRisco nivel;

	@Enumerated(EnumType.STRING)
	@Column(name = "nivel_alagamento")
	private NivelRisco nivelAlagamento;

	@Enumerated(EnumType.STRING)
	@Column(name = "nivel_deslizamento")
	private NivelRisco nivelDeslizamento;

	@Column(name = "indice_alagamento")
	private double indiceAlagamento;

	@Column(name = "indice_deslizamento")
	private double indiceDeslizamento;

	@Column(name = "chuva_3h")
	private double chuva3h;

	@Column(name = "chuva_24h")
	private double chuva24h;

	@Column(name = "chuva_72h")
	private double chuva72h;

	@Column(name = "previsao_6h")
	private double previsao6h;

	@Column(name = "previsao_24h")
	private double previsao24h;

	@Column(name = "mare_max_6h")
	private Double mareMax6h;

	/** Motivos separados por quebra de linha. */
	@Column(length = 2000)
	private String motivos;

	protected Avaliacao() {
	}

	public Avaliacao(Bairro bairro, OffsetDateTime calculadoEm, Indicadores ind, ResultadoRisco r) {
		this.bairro = bairro;
		this.calculadoEm = calculadoEm;
		this.nivel = r.nivel();
		this.nivelAlagamento = r.nivelAlagamento();
		this.nivelDeslizamento = r.nivelDeslizamento();
		this.indiceAlagamento = r.indiceAlagamento();
		this.indiceDeslizamento = r.indiceDeslizamento();
		this.chuva3h = arred(ind.chuva3h());
		this.chuva24h = arred(ind.chuva24h());
		this.chuva72h = arred(ind.chuva72h());
		this.previsao6h = arred(ind.previsao6h());
		this.previsao24h = arred(ind.previsao24h());
		this.mareMax6h = ind.mareMax6h() == null ? null : Math.round(ind.mareMax6h() * 100) / 100.0;
		this.motivos = String.join("\n", r.motivos());
	}

	private static double arred(double v) {
		return Math.round(v * 10) / 10.0;
	}

	public Long getId() { return id; }
	public Bairro getBairro() { return bairro; }
	public OffsetDateTime getCalculadoEm() { return calculadoEm; }
	public NivelRisco getNivel() { return nivel; }
	public NivelRisco getNivelAlagamento() { return nivelAlagamento; }
	public NivelRisco getNivelDeslizamento() { return nivelDeslizamento; }
	public double getIndiceAlagamento() { return indiceAlagamento; }
	public double getIndiceDeslizamento() { return indiceDeslizamento; }
	public double getChuva3h() { return chuva3h; }
	public double getChuva24h() { return chuva24h; }
	public double getChuva72h() { return chuva72h; }
	public double getPrevisao6h() { return previsao6h; }
	public double getPrevisao24h() { return previsao24h; }
	public Double getMareMax6h() { return mareMax6h; }
	public String getMotivos() { return motivos; }

}
