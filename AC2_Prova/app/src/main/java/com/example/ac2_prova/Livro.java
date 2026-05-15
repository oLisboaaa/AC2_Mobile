package com.example.ac2_prova;

public class Livro {

    private String id;
    private String titulo;
    private String autor;
    private String genero;
    private String ano;
    private String status;
    private boolean favorito;

    // Construtor vazio obrigatorio para o Firestore funcionar com toObject()
    public Livro() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getAutor() { return autor; }
    public void setAutor(String autor) { this.autor = autor; }

    public String getGenero() { return genero; }
    public void setGenero(String genero) { this.genero = genero; }

    public String getAno() { return ano; }
    public void setAno(String ano) { this.ano = ano; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public boolean isFavorito() { return favorito; }
    public void setFavorito(boolean favorito) { this.favorito = favorito; }
}