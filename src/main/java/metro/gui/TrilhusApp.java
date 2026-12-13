package metro.gui;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import metro.FloydWarshall;
import metro.Grafo;
import metro.LeitorGrafo;
import metro.ResultadoFloydWarshall;
import java.nio.file.Path;

public class TrilhusApp extends Application {

    private Grafo grafo;
    private ResultadoFloydWarshall resultado;
    private BorderPane raiz;
    private HBox telaInicial;
    private String arquivoAtual;
    private Label rotuloRodape;

    @Override
    public void start(Stage palco) throws Exception {
        palco.initStyle(StageStyle.UNDECORATED);

        arquivoAtual = "dados/metro-10.json";
        grafo = LeitorGrafo.lerDeArquivo(arquivoAtual);
        resultado = FloydWarshall.executar(grafo, false);

        raiz = new BorderPane();
        telaInicial = criarConteudo();
        raiz.setTop(new BarraTitulo(palco));
        raiz.setCenter(telaInicial);
        raiz.setBottom(criarRodape());

        Scene cena = new Scene(raiz, 1280, 720);
        cena.getStylesheets().add(getClass().getResource("/css/trilhus.css").toExternalForm());

        palco.setTitle("Trilhus - Metrô de São Paulo"); // aparece na barra de tarefas
        palco.getIcons().add(carregarImagem("logo.png"));
        palco.setScene(cena);
        palco.show();
    }

    // Centro da tela: desenho da logo à esquerda, cartão do menu à direita
    private HBox criarConteudo() {
        // Painel vazio: a imagem de fundo (logo + cidade) é aplicada pelo CSS
        StackPane ladoEsquerdo = new StackPane();
        ladoEsquerdo.getStyleClass().add("lado-esquerdo");
        HBox.setHgrow(ladoEsquerdo, Priority.ALWAYS);

        VBox cartao = criarCartaoMenu();
        HBox.setMargin(cartao, new Insets(24, 40, 24, 24));

        HBox conteudo = new HBox(ladoEsquerdo, cartao);
        conteudo.getStyleClass().add("conteudo");
        conteudo.setAlignment(Pos.CENTER); // centraliza o cartão na vertical
        return conteudo;
    }

    private VBox criarCartaoMenu() {
        // Cabeçalho: trem + divisória + título e subtítulo
        Region divisorCabecalho = new Region();
        divisorCabecalho.getStyleClass().add("cartao-divisor");

        Label titulo = new Label("Menu Principal");
        titulo.getStyleClass().add("cartao-titulo");

        Label subtitulo = new Label("Explore a rede do metrô e encontre os melhores caminhos!");
        subtitulo.getStyleClass().add("cartao-subtitulo");

        HBox cabecalho = new HBox(
                criarImagem("menu-topo.png", 56),
                divisorCabecalho,
                new VBox(2, titulo, subtitulo));
        cabecalho.getStyleClass().add("cartao-cabecalho");

        // Itens do menu
        VBox itens = new VBox(6,
                criarItemMenu("menu1.png", "Listar estações", this::abrirTelaEstacoes),
                criarItemMenu("menu2.png", "Listar trechos diretos", this::abrirTelaTrechos),
                criarItemMenu("menu3.png", "Consultar menor caminho\nentre duas estações",
                        this::abrirTelaConsultaCaminho),
                criarItemMenu("menu4.png", "Mostrar matriz inicial e final", this::abrirTelaMatrizes),
                // >>> AJUSTE AQUI: antes era () -> System.out.println("Passo a passo")
                criarItemMenu("menu5.png", "Mostrar passo a passo do algoritmo", this::abrirTelaPassoAPasso),
                criarItemMenu("menu6.png", "Medir tempo de execução", this::abrirTelaTempo),
                criarItemMenu("menu7.png", "Trocar arquivo de dados", this::abrirTelaTrocarArquivo),
                criarItemMenu("menu8.png", "Sair", Platform::exit)
        );
        itens.getStyleClass().add("cartao-itens");

        VBox cartao = new VBox(cabecalho, itens);
        cartao.getStyleClass().add("cartao");
        cartao.setPrefWidth(480);
        cartao.setMinWidth(480);
        cartao.setMaxHeight(Region.USE_PREF_SIZE); // altura só do tamanho do conteúdo
        return cartao;
    }

    // Uma opção do menu: [ícone] | texto ............ [seta]
    private HBox criarItemMenu(String arquivoIcone, String texto, Runnable acao) {
        StackPane areaIcone = new StackPane(criarImagem(arquivoIcone, 34));
        areaIcone.setMinWidth(56);
        areaIcone.setPrefWidth(56); // largura fixa mantém todas as divisórias alinhadas

        Region divisor = new Region();
        divisor.getStyleClass().add("item-menu-divisor");
        HBox.setMargin(divisor, new Insets(4, 0, 4, 0));

        Label rotulo = new Label(texto);
        rotulo.getStyleClass().add("item-menu-texto");
        rotulo.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(rotulo, Priority.ALWAYS); // empurra a seta para a direita

        HBox item = new HBox(14, areaIcone, divisor, rotulo, criarImagem("seta.png", 18));
        item.getStyleClass().add("item-menu");
        item.setOnMouseClicked(evento -> acao.run());
        return item;
    }

    private HBox criarRodape() {
        rotuloRodape = new Label();
        rotuloRodape.getStyleClass().add("rodape-texto");
        atualizarRodape();

        HBox rodape = new HBox(rotuloRodape);
        rodape.getStyleClass().add("rodape");
        return rodape;
    }

    private ImageView criarImagem(String arquivo, double altura) {
        ImageView imagem = new ImageView(carregarImagem(arquivo));
        imagem.setFitHeight(altura);
        imagem.setPreserveRatio(true);
        imagem.setSmooth(true);
        return imagem;
    }

    private Image carregarImagem(String arquivo) {
        return new Image(getClass().getResourceAsStream("/imagens/" + arquivo));
    }

    private void abrirTelaEstacoes() {
        raiz.setCenter(new TelaEstacoes(grafo, this::voltarParaInicio));
    }

    private void voltarParaInicio() {
        raiz.setCenter(telaInicial);
    }

    private void abrirTelaConsultaCaminho() {
        raiz.setCenter(new TelaConsultaCaminho(grafo, resultado, this::voltarParaInicio));
    }

    private void abrirTelaTrechos() {
        raiz.setCenter(new TelaTrechos(grafo, this::voltarParaInicio));
    }

    private void atualizarRodape() {
        String nomeArquivo = Path.of(arquivoAtual).getFileName().toString();
        rotuloRodape.setText("Trilhus v1.0  |  Algoritmo: Floyd-Warshall  |  Arquivo: "
                + nomeArquivo + " (" + grafo.getTamanho() + " estações)");
    }

    private void abrirTelaTrocarArquivo() {
        raiz.setCenter(new TelaTrocarArquivo(arquivoAtual, this::usarArquivo, this::voltarParaInicio));
    }

    private void usarArquivo(String caminho, Grafo novoGrafo) {
        grafo = novoGrafo;
        resultado = FloydWarshall.executar(novoGrafo, false);
        arquivoAtual = caminho;
        atualizarRodape();
    }

    private void abrirTelaTempo() {
        raiz.setCenter(new TelaTempo(this::voltarParaInicio));
    }

    private void abrirTelaMatrizes() {
        raiz.setCenter(new TelaMatrizes(this::voltarParaInicio));
    }

    private void abrirTelaPassoAPasso() {
        raiz.setCenter(new TelaPassoAPasso(this::voltarParaInicio));
    }
}
