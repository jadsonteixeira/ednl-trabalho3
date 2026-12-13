package metro;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public class MedidorTempo {

    public static final long AQUECIMENTO_MS = 300;
    public static final int LOTES = 5;

    public record Medicao(String arquivo, int estacoes, int trechos, int repeticoes, double mediaMicros) { }

    public static List<Medicao> medirArquivos(String pasta, List<String> nomesDosArquivos, int repeticoes) {

        List<Medicao> medicoes = new ArrayList<>();

        for (String nome : nomesDosArquivos) {
            try {
                Grafo grafo = LeitorGrafo.lerDeArquivo(new File(pasta, nome).getPath());
                medicoes.add(medir(nome, grafo, repeticoes));
            } catch (Exception e) {

            }
        }

        medicoes.sort(Comparator.comparingInt(Medicao::estacoes));

        return medicoes;
    }

    public static Medicao medir(String nomeArquivo, Grafo grafo, int repeticoes) {

        long limite = System.nanoTime() + AQUECIMENTO_MS * 1_000_000L;
        while (System.nanoTime() < limite) {
            FloydWarshall.executar(grafo, false);
        }

        double[] mediasDosLotes = new double[LOTES];
        for (int lote = 0; lote < LOTES; lote++) {
            long inicio = System.nanoTime();
            for (int i = 0; i < repeticoes; i++) {
                FloydWarshall.executar(grafo, false);
            }
            long fim = System.nanoTime();
            mediasDosLotes[lote] = (fim - inicio) / 1000.0 / repeticoes; // nanossegundos -> microssegundos
        }
        Arrays.sort(mediasDosLotes);
        double mediana = mediasDosLotes[LOTES / 2];

        return new Medicao(nomeArquivo, grafo.getTamanho(), grafo.getTrechosDiretos().size(),
                repeticoes, mediana);
    }
}