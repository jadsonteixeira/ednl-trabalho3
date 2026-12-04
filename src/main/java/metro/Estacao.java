package metro;

import java.util.List;

public class Estacao {

    private String nome;
    private String sigla;
    private String bairro;
    private List<String> linhas;

    public Estacao(String sigla, String nome, String bairro, List<String> linhas) {
        this.sigla = sigla;
        this.nome = nome;
        this.bairro = bairro;
        this.linhas = linhas;
    }

    public String getNome() {
        return nome;
    }

    public String getSigla() {
        return sigla;
    }

    public String getBairro() {
        return bairro;
    }

    public List<String> getLinhas() {
        return linhas;
    }

    public boolean isIntegracao() {
        return linhas.size() > 1;
    }

    @Override
    public String toString() {
        return nome + " (" + bairro + ")";
    }
}
