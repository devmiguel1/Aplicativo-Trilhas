package br.ucsal.trilhas;

/**
 * Representa um registro da tabela "trilha".
 */
public class Trilha {
    public long id;
    public String nome;
    public long inicio;              // data/hora de início (milissegundos)
    public long fim;                 // data/hora de fim (milissegundos)
    public double velocidadeMedia;   // km/h
    public double velocidadeMaxima;  // km/h
    public double distancia;         // metros
}
