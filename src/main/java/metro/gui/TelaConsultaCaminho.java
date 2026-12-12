package metro.gui;

import java.util.List;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import metro.Estacao;
import metro.Grafo;
import metro.ResultadoFloydWarshall;

public class TelaConsultaCaminho extends VBox {

    private final Grafo grafo;
    private final ResultadoFloydWarshall resultado;
    private final PainelGrafo painelGrafo;
    private final ComboBox<Estacao> comboOrigem;
    private final ComboBox<Estacao> comboDestino;
    private final VBox areaResultado = new VBox(10); // aqui aparecem a distância e os passos

    public TelaConsultaCaminho(Grafo grafo, ResultadoFloydWarshall resultado, Runnable aoVoltar) {
        this.grafo = grafo;
        this.resultado = resultado;
        this.painelGrafo = new PainelGrafo(grafo);
        this.comboOrigem = criarComboEstacoes("Selecione a origem");
        this.comboDestino = criarComboEstacoes("Selecione o destino");
        getStyleClass().add("tela");

        painelGrafo.setAoClicarEstacao(this::selecionarPeloGrafo);

        HBox corpo = criarCorpo();
        VBox.setVgrow(corpo, Priority.ALWAYS);

        getChildren().addAll(
                Componentes.criarCabecalho(
                        "Consultar menor caminho",
                        "Escolha a origem e o destino nas caixas ou clicando nas estações do grafo",
                        aoVoltar),
                corpo);

        atualizarResultado(); // mostra a mensagem inicial
    }

    // ===== Layout =====

    private HBox criarCorpo() {
        Button limpar = new Button("Limpar seleção");
        limpar.getStyleClass().add("botao-secundario");
        limpar.setOnAction(evento -> {
            // clearSelection() faz o texto "Selecione..." voltar a aparecer na caixa
            comboOrigem.getSelectionModel().clearSelection();
            comboDestino.getSelectionModel().clearSelection();
        });

        VBox painelConsulta = new VBox(8,
                Componentes.criarTituloPainel("Consulta"),
                criarRotuloCampo("Origem"), comboOrigem,
                criarRotuloCampo("Destino"), comboDestino,
                limpar);
        painelConsulta.getStyleClass().add("painel");

        areaResultado.getStyleClass().add("area-resultado");
        ScrollPane rolagem = new ScrollPane(areaResultado);
        rolagem.setFitToWidth(true);
        rolagem.getStyleClass().add("rolagem");
        VBox.setVgrow(rolagem, Priority.ALWAYS);

        VBox painelResultado = new VBox(12, Componentes.criarTituloPainel("Resultado"), rolagem);
        painelResultado.getStyleClass().add("painel");
        VBox.setVgrow(painelResultado, Priority.ALWAYS);

        VBox colunaEsquerda = new VBox(16, painelConsulta, painelResultado);
        colunaEsquerda.setMinWidth(440);
        colunaEsquerda.setPrefWidth(440);

        VBox.setVgrow(painelGrafo, Priority.ALWAYS);
        VBox painelDireito = new VBox(12,
                Componentes.criarTituloPainel("Grafo da rede (o caminho mais curto aparece destacado)"),
                painelGrafo,
                PainelGrafo.criarLegenda());
        painelDireito.getStyleClass().add("painel");
        HBox.setHgrow(painelDireito, Priority.ALWAYS);

        HBox corpo = new HBox(20, colunaEsquerda, painelDireito);
        corpo.setPadding(new Insets(0, 32, 24, 32));
        return corpo;
    }

    private Label criarRotuloCampo(String texto) {
        Label rotulo = new Label(texto);
        rotulo.getStyleClass().add("campo-rotulo");
        return rotulo;
    }

    // Caixa de seleção com todas as estações; mostra "Nome (SIGLA)"
    private ComboBox<Estacao> criarComboEstacoes(String textoVazio) {
        ComboBox<Estacao> combo = new ComboBox<>();
        combo.getItems().addAll(grafo.getEstacoes());
        combo.setPromptText(textoVazio);
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Estacao estacao) {
                return (estacao == null) ? "" : estacao.getNome() + " (" + estacao.getSigla() + ")";
            }

            @Override
            public Estacao fromString(String texto) {
                return null; // a caixa não é editável, então não precisamos converter texto em estação
            }
        });

        // Sempre que o usuário escolhe uma estação, o resultado é recalculado
        combo.valueProperty().addListener((obs, antigo, novo) -> atualizarResultado());
        return combo;
    }

    // ===== Lógica da consulta =====

    // 1º clique no grafo = origem, 2º = destino, 3º recomeça com nova origem
    private void selecionarPeloGrafo(Estacao estacao) {
        if (comboOrigem.getValue() == null) {
            comboOrigem.setValue(estacao);
        } else if (comboDestino.getValue() == null) {
            comboDestino.setValue(estacao);
        } else {
            comboOrigem.setValue(estacao);
            comboDestino.getSelectionModel().clearSelection();
        }
    }

    private void atualizarResultado() {
        Estacao origem = comboOrigem.getValue();
        Estacao destino = comboDestino.getValue();

        if (origem == null || destino == null) {
            painelGrafo.setCaminho(List.of());
            mostrarMensagem("Escolha a origem e o destino para ver o menor caminho.");
            return;
        }

        int indiceOrigem = grafo.indiceDe(origem.getSigla());
        int indiceDestino = grafo.indiceDe(destino.getSigla());

        // O Floyd-Warshall já fez o trabalho pesado ao carregar o arquivo: aqui só consultamos o resultado
        List<Integer> caminho = resultado.reconstruirCaminho(indiceOrigem, indiceDestino);
        painelGrafo.setCaminho(caminho);

        if (caminho.isEmpty()) {
            mostrarMensagem("Não existe caminho entre essas estações.");
        } else if (indiceOrigem == indiceDestino) {
            mostrarMensagem("A origem e o destino são a mesma estação (0,0 km).");
        } else {
            mostrarCaminho(caminho, resultado.getDistancia(indiceOrigem, indiceDestino));
        }
    }

    // ===== Painel de resultado =====

    private void mostrarMensagem(String texto) {
        Label mensagem = new Label(texto);
        mensagem.setWrapText(true);
        mensagem.getStyleClass().add("mensagem");
        areaResultado.getChildren().setAll(mensagem);
    }

    private void mostrarCaminho(List<Integer> caminho, double distanciaTotal) {
        Label total = new Label(String.format("%.1f km", distanciaTotal));
        total.getStyleClass().add("resultado-destaque");

        int intermediarias = caminho.size() - 2;
        String textoParadas = (intermediarias == 0)
                ? "Trecho direto, sem estações intermediárias"
                : "Passa por " + intermediarias
                  + (intermediarias == 1 ? " estação intermediária" : " estações intermediárias");
        Label paradas = new Label(textoParadas);
        paradas.getStyleClass().add("resultado-info");

        areaResultado.getChildren().setAll(total, paradas);

        double[][] matriz = grafo.getMatriz();
        for (int posicao = 0; posicao < caminho.size(); posicao++) {
            Estacao estacao = grafo.getEstacoes().get(caminho.get(posicao));

            String papel = null;
            if (posicao == 0) {
                papel = "Origem";
            } else if (posicao == caminho.size() - 1) {
                papel = "Destino";
            }
            areaResultado.getChildren().add(criarPasso(posicao + 1, estacao, papel));

            // Entre uma estação e a próxima, mostramos a distância do trecho direto
            if (posicao < caminho.size() - 1) {
                double trecho = matriz[caminho.get(posicao)][caminho.get(posicao + 1)];
                Label ligacao = new Label("↓  " + String.format("%.1f km", trecho));
                ligacao.getStyleClass().add("passo-ligacao");
                areaResultado.getChildren().add(ligacao);
            }
        }
    }

    // Uma estação do percurso: [número] Nome (SIGLA) / linhas ........ [Origem/Destino]
    private HBox criarPasso(int numero, Estacao estacao, String papel) {
        Label rotuloNumero = new Label(String.valueOf(numero));
        rotuloNumero.getStyleClass().add("passo-numero");

        Label nome = new Label(estacao.getNome() + " (" + estacao.getSigla() + ")");
        nome.getStyleClass().add("passo-nome");

        Label linhas = new Label("Linhas: " + String.join(", ", estacao.getLinhas()));
        linhas.getStyleClass().add("passo-linhas");

        HBox passo = new HBox(12, rotuloNumero, new VBox(2, nome, linhas));
        passo.setAlignment(Pos.CENTER_LEFT);
        passo.getStyleClass().add("passo");

        if (papel != null) {
            Region espaco = new Region();
            HBox.setHgrow(espaco, Priority.ALWAYS);

            Label rotuloPapel = new Label(papel);
            rotuloPapel.getStyleClass().add("passo-papel");
            passo.getChildren().addAll(espaco, rotuloPapel);
        }
        return passo;
    }
}