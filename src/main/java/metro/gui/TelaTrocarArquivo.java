package metro.gui;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import metro.Grafo;
import metro.LeitorGrafo;

public class TelaTrocarArquivo extends VBox {

    private static final String PASTA_DADOS = "dados";

    // Um arquivo da pasta: se foi lido com sucesso, "grafo" vem preenchido; senão, "erro" diz o motivo
    private record ArquivoDados(String caminho, String nome, Grafo grafo, String erro) { }

    private final List<ArquivoDados> arquivos;
    private final BiConsumer<String, Grafo> aoEscolher; // avisa a TrilhusApp qual arquivo foi escolhido
    private final VBox listaCartoes = new VBox(12);
    private final Label mensagem = new Label();
    private String nomeEmUso; // nome do arquivo que está sendo usado pelo programa

    public TelaTrocarArquivo(String arquivoAtual, BiConsumer<String, Grafo> aoEscolher, Runnable aoVoltar) {
        this.nomeEmUso = new File(arquivoAtual).getName();
        this.aoEscolher = aoEscolher;
        this.arquivos = lerArquivosDaPasta();
        getStyleClass().add("tela");

        HBox corpo = criarCorpo();
        VBox.setVgrow(corpo, Priority.ALWAYS);

        getChildren().addAll(
                Componentes.criarCabecalho(
                        "Trocar arquivo de dados",
                        "Escolha qual rede de metrô o Trilhus vai usar nas outras telas",
                        aoVoltar),
                corpo);

        montarCartoes();
    }

    // ===== Leitura dos arquivos da pasta =====

    // Lê cada .json da pasta "dados". Um arquivo com problema não derruba o programa:
    // ele aparece na lista com a mensagem de erro e sem o botão de usar.
    private List<ArquivoDados> lerArquivosDaPasta() {
        List<ArquivoDados> lista = new ArrayList<>();

        File[] arquivosJson = new File(PASTA_DADOS).listFiles((pasta, nome) -> nome.endsWith(".json"));
        if (arquivosJson == null) {
            return lista; // pasta não encontrada
        }
        Arrays.sort(arquivosJson); // ordem alfabética: metro-10, metro-20, metro-50

        for (File arquivo : arquivosJson) {
            try {
                Grafo grafo = LeitorGrafo.lerDeArquivo(arquivo.getPath());
                lista.add(new ArquivoDados(arquivo.getPath(), arquivo.getName(), grafo, null));
            } catch (Exception e) {
                lista.add(new ArquivoDados(arquivo.getPath(), arquivo.getName(), null,
                        "Não foi possível ler este arquivo (verifique o JSON)."));
            }
        }
        return lista;
    }

    // ===== Layout =====

    private HBox criarCorpo() {
        mensagem.getStyleClass().add("resultado-info");
        mensagem.setWrapText(true);
        mensagem.setText("O arquivo marcado como \"Em uso\" é o que as outras telas estão usando.");

        listaCartoes.getStyleClass().add("area-resultado");
        ScrollPane rolagem = new ScrollPane(listaCartoes);
        rolagem.setFitToWidth(true);
        rolagem.getStyleClass().add("rolagem");
        VBox.setVgrow(rolagem, Priority.ALWAYS);

        VBox painel = new VBox(14,
                Componentes.criarTituloPainel("Arquivos disponíveis na pasta \"" + PASTA_DADOS + "\""),
                rolagem,
                mensagem);
        painel.getStyleClass().add("painel");
        painel.setPrefWidth(780);
        painel.setMaxWidth(780);

        HBox corpo = new HBox(painel);
        corpo.setAlignment(Pos.TOP_CENTER);
        corpo.setPadding(new Insets(0, 32, 24, 32));
        return corpo;
    }

    // Recria a lista de cartões (usado na abertura e depois de trocar o arquivo, para atualizar o "Em uso")
    private void montarCartoes() {
        listaCartoes.getChildren().clear();

        if (arquivos.isEmpty()) {
            Label vazio = new Label("Nenhum arquivo .json encontrado na pasta \"" + PASTA_DADOS + "\".");
            vazio.getStyleClass().add("mensagem");
            listaCartoes.getChildren().add(vazio);
            return;
        }

        for (ArquivoDados arquivo : arquivos) {
            listaCartoes.getChildren().add(criarCartaoArquivo(arquivo));
        }
    }

    // Um cartão: [número de estações] nome do arquivo / detalhes ........ [Em uso] ou [Usar este arquivo]
    private HBox criarCartaoArquivo(ArquivoDados arquivo) {
        boolean legivel = (arquivo.grafo() != null);
        boolean emUso = arquivo.nome().equals(nomeEmUso);

        Label numero = new Label(legivel ? String.valueOf(arquivo.grafo().getTamanho()) : "!");
        numero.getStyleClass().add("arquivo-numero");

        Label nome = new Label(arquivo.nome());
        nome.getStyleClass().add("arquivo-nome");

        Label detalhe = new Label(legivel ? descrever(arquivo.grafo()) : arquivo.erro());
        detalhe.getStyleClass().add("arquivo-detalhe");

        Region espaco = new Region();
        HBox.setHgrow(espaco, Priority.ALWAYS);

        HBox cartao = new HBox(16, numero, new VBox(3, nome, detalhe), espaco);
        cartao.setAlignment(Pos.CENTER_LEFT);
        cartao.getStyleClass().add("cartao-arquivo");

        if (emUso) {
            cartao.getStyleClass().add("cartao-arquivo-em-uso");
            Label etiqueta = new Label("Em uso");
            etiqueta.getStyleClass().add("etiqueta-em-uso");
            cartao.getChildren().add(etiqueta);
        } else if (legivel) {
            Button usar = new Button("Usar este arquivo");
            usar.getStyleClass().add("botao-principal");
            usar.setOnAction(evento -> escolher(arquivo));
            cartao.getChildren().add(usar);
        }
        return cartao;
    }

    private String descrever(Grafo grafo) {
        return grafo.getTamanho() + " estações  ·  " + grafo.getTrechosDiretos().size() + " trechos diretos";
    }

    // ===== Ação =====

    private void escolher(ArquivoDados arquivo) {
        aoEscolher.accept(arquivo.caminho(), arquivo.grafo()); // a TrilhusApp passa a usar este grafo
        nomeEmUso = arquivo.nome();
        montarCartoes(); // atualiza a etiqueta "Em uso"

        mensagem.setText("Arquivo " + arquivo.nome() + " carregado (" + descrever(arquivo.grafo())
                + "). As outras telas já usam este arquivo.");
    }
}