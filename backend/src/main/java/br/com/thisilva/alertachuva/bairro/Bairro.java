package br.com.thisilva.alertachuva.bairro;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Bairro {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true)
	private String slug;

	@Column(nullable = false)
	private String nome;

	/** Região Político-Administrativa (1 a 6). */
	private int rpa;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private Terreno terreno;

	private double latitude;

	private double longitude;

	/** De 0 a 1: quanto o bairro costuma alagar. */
	@Column(name = "susc_alagamento")
	private double suscAlagamento;

	/** De 0 a 1: quanto o bairro tem de encosta ocupada. */
	@Column(name = "susc_deslizamento")
	private double suscDeslizamento;

	protected Bairro() {
	}

	public Bairro(String slug, String nome, int rpa, Terreno terreno, double latitude, double longitude,
			double suscAlagamento, double suscDeslizamento) {
		this.slug = slug;
		this.nome = nome;
		this.rpa = rpa;
		this.terreno = terreno;
		this.latitude = latitude;
		this.longitude = longitude;
		this.suscAlagamento = suscAlagamento;
		this.suscDeslizamento = suscDeslizamento;
	}

	public Long getId() { return id; }
	public String getSlug() { return slug; }
	public String getNome() { return nome; }
	public int getRpa() { return rpa; }
	public Terreno getTerreno() { return terreno; }
	public double getLatitude() { return latitude; }
	public double getLongitude() { return longitude; }
	public double getSuscAlagamento() { return suscAlagamento; }
	public double getSuscDeslizamento() { return suscDeslizamento; }

}
