package metro;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public class MedidorTempo {

    public static final long AQUECIMENTO_MS = 300; // tempo rodando o algoritmo antes de medir
    public static final int LOTES = 5;             // quantos lotes de medição por arquivo

    // Resultado da medição de um arquivo
    public record Medicao(String arquivo, int estacoes, int trechos, int repeticoes, double mediaMicros) { }

    // Mede o Floyd-Warshall em cada .json da pasta, do menor para o maior grafo
    public static List<Medicao> medirPasta(String pasta, int repeticoes) {
        List<Medicao> medicoes = new ArrayList<>();

        File[] arquivos = new File(pasta).listFiles((diretorio, nome) -> nome.endsWith(".json"));
        if (arquivos == null) {
            return medicoes; // pasta não encontrada
        }
        Arrays.sort(arquivos);

        for (File arquivo : arquivos) {
            try {
                Grafo grafo = LeitorGrafo.lerDeArquivo(arquivo.getPath());
                medicoes.add(medir(arquivo.getName(), grafo, repeticoes));
            } catch (Exception e) {
                // arquivo inválido: fica de fora da comparação
            }
        }

        medicoes.sort(Comparator.comparingInt(Medicao::estacoes));
        return medicoes;
    }

    // Mede o tempo médio de uma execução do Floyd-Warshall sobre o grafo, em microssegundos
    public static Medicao medir(String nomeArquivo, Grafo grafo, int repeticoes) {
        // Aquecimento: a JVM só otimiza o código depois de executá-lo várias vezes.
        // Sem isso, o primeiro arquivo medido pareceria muito mais lento do que é.
        long limite = System.nanoTime() + AQUECIMENTO_MS * 1_000_000L;
        while (System.nanoTime() < limite) {
            FloydWarshall.executar(grafo, false);
        }

        // Mede em vários lotes e fica com a mediana, para um valor ruim isolado não distorcer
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