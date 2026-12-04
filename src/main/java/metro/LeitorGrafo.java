package metro;

import com.google.gson.Gson;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class LeitorGrafo {

    // Espelha a estrutura do JSON: uma lista de estações e uma lista de trechos
    private record DadosMetro(List<Estacao> estacoes, List<Trecho> trechos) {}

    public static Grafo lerDeArquivo(String caminho) throws IOException {

        String conteudo = Files.readString(Path.of(caminho));
        DadosMetro dados = new Gson().fromJson(conteudo, DadosMetro.class);

        Grafo grafo = new Grafo(dados.estacoes());

        for (Trecho t : dados.trechos()) {
            grafo.adicionarTrecho(t.getOrigem(), t.getDestino(), t.getDistanciaKm());
        }

        return grafo;
    }
}
