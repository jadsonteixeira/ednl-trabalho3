package metro.gui;

import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import metro.Estacao;
import metro.Grafo;
import metro.Trecho;

import java.util.List;
import java.util.function.Consumer;

public class PainelGrafo extends Pane {

    private static final Color COR_AZUL = Color.web("#1E5BB8");
    private static final Color COR_VERDE = Color.web("#0A9B4B");
    private static final Color COR_AMARELA = Color.web("#F5B800");
    private static final Color COR_VERMELHA = Color.web("#E3262E");
    private static final Color COR_INTEGRACAO = Color.web("#0B2A5B");

    private static final Color COR_ARESTA = Color.web("#9FB2CC");
    private static final Color COR_DESTAQUE = Color.web("#1565C0");

    private final Grafo grafo;
    private final double[][] posicoes;

    private int indiceSelecionado = -1;          // estação escolhida (destaca os trechos ligados a ela)
    private List<Integer> caminho = List.of();   // caminho destacado, na ordem (vazio = nenhum)
    private Consumer<Estacao> aoClicarEstacao = estacao -> { };

    public PainelGrafo(Grafo grafo) {
        this.grafo = grafo;
        this.posicoes = LayoutForcas.calcular(grafo); // >>> ADICIONAR: calcula onde cada estação fica
        getStyleClass().add("painel-grafo");
        setMinSize(0, 0);

        // Redesenha quando o tamanho da área muda (inclusive na primeira vez que aparece)
        widthProperty().addListener((obs, antigo, novo) -> desenhar());
        heightProperty().addListener((obs, antigo, novo) -> desenhar());
    }

    // ===== O que quem usa o painel pode pedir =====

    public void setEstacaoSelecionada(int indice) {
        this.indiceSelecionado = indice;
        desenhar();
    }

    public void setCaminho(List<Integer> caminho) {
        this.caminho = caminho;
        desenhar();
    }

    public void setAoClicarEstacao(Consumer<Estacao> acao) {
        this.aoClicarEstacao = acao;
    }

    // ===== Desenho =====

    private void desenhar() {
        getChildren().clear();

        double largura = getWidth();
        double altura = getHeight();
        if (largura < 100 || altura < 100) {
            return; // a área ainda não tem tamanho
        }

        int total = grafo.getTamanho();
        boolean temCaminho = !caminho.isEmpty();
        boolean poucasEstacoes = total <= 20;
        double raioVertice = poucasEstacoes ? 15 : 10;   // com muitas estações, círculos menores
        double tamanhoFonte = poucasEstacoes ? 11 : 8;

        // Agora usamos as posições do LayoutForcas, convertidas de 0..1 para pixels.
        double margem = raioVertice + 25;
        double[] x = new double[total];
        double[] y = new double[total];
        for (int i = 0; i < total; i++) {
            x[i] = margem + posicoes[i][0] * (largura - 2 * margem);
            y[i] = margem + posicoes[i][1] * (altura - 2 * margem);
        }

        LayoutForcas.afastarSobrepostas(x, y, 2 * raioVertice + 8,
                margem, largura - margem, margem, altura - margem);

        // 1º as arestas (ficam atrás dos círculos)
        for (Trecho trecho : grafo.getTrechosDiretos()) {
            int origem = grafo.indiceDe(trecho.getOrigem());
            int destino = grafo.indiceDe(trecho.getDestino());

            boolean noCaminho = estaNoCaminho(origem, destino);
            boolean ligadaASelecionada = (origem == indiceSelecionado || destino == indiceSelecionado);
            boolean esmaecida = temCaminho && !noCaminho;

            Line linha = new Line(x[origem], y[origem], x[destino], y[destino]);
            linha.setStroke((noCaminho || ligadaASelecionada) ? COR_DESTAQUE : COR_ARESTA);
            linha.setStrokeWidth(noCaminho ? 6 : (ligadaASelecionada ? 4 : 2));
            if (esmaecida) {
                linha.setOpacity(0.35);
            }
            getChildren().add(linha);

            if (poucasEstacoes) { // o peso só aparece quando cabe sem poluir
                double meioX = (x[origem] + x[destino]) / 2;
                double meioY = (y[origem] + y[destino]) / 2;

                Text peso = new Text(String.format("%.1f", trecho.getDistanciaKm()));
                peso.setFont(Font.font("System", FontWeight.BOLD, 11));
                peso.setFill(Color.web("#4A5A75"));
                double larguraTexto = peso.getLayoutBounds().getWidth();
                peso.setX(meioX - larguraTexto / 2);
                peso.setY(meioY + 2);

                // fundo branco atrás do número, para ler bem sobre qualquer linha
                Rectangle fundo = new Rectangle(meioX - larguraTexto / 2 - 3, meioY - 10, larguraTexto + 6, 15);
                fundo.setArcWidth(8);
                fundo.setArcHeight(8);
                fundo.setFill(Color.WHITE);

                if (esmaecida) {
                    fundo.setOpacity(0.35);
                    peso.setOpacity(0.35);
                }
                fundo.setMouseTransparent(true);
                peso.setMouseTransparent(true);
                getChildren().addAll(fundo, peso);
            }
        }

        // 2º os vértices (círculo com a sigla dentro)
        for (int i = 0; i < total; i++) {
            Estacao estacao = grafo.getEstacoes().get(i);
            boolean selecionada = (i == indiceSelecionado);
            boolean noCaminho = caminho.contains(i);
            boolean extremidade = temCaminho && (i == caminho.get(0) || i == caminho.get(caminho.size() - 1));
            boolean enfatizada = selecionada || noCaminho;

            Circle circulo = new Circle(x[i], y[i], raioVertice);
            circulo.setStroke(corDaEstacao(estacao));
            circulo.setStrokeWidth(enfatizada ? (poucasEstacoes ? 6 : 4) : (poucasEstacoes ? 4 : 3));
            circulo.setCursor(Cursor.HAND);

            Color corSigla = COR_INTEGRACAO;
            if (extremidade) {                       // origem e destino: preenchidos de azul-escuro
                circulo.setFill(COR_INTEGRACAO);
                corSigla = Color.WHITE;
            } else if (enfatizada) {
                circulo.setFill(Color.web("#EAF2FF"));
            } else {
                circulo.setFill(Color.WHITE);
            }

            circulo.setOnMouseClicked(evento -> {
                aoClicarEstacao.accept(estacao);
                evento.consume(); // não deixa o clique "vazar" para o painel
            });

            Text sigla = new Text(estacao.getSigla());
            sigla.setFont(Font.font("System", FontWeight.BOLD, tamanhoFonte));
            sigla.setFill(corSigla);
            sigla.setX(x[i] - sigla.getLayoutBounds().getWidth() / 2);
            sigla.setY(y[i] + tamanhoFonte / 3);
            sigla.setMouseTransparent(true); // o clique passa para o círculo

            if (temCaminho && !noCaminho) {      // quem está fora do caminho fica esmaecido
                circulo.setOpacity(0.35);
                sigla.setOpacity(0.35);
            }

            getChildren().addAll(circulo, sigla);
        }
    }

    // O trecho entre as estações a e b faz parte do caminho destacado?
    private boolean estaNoCaminho(int a, int b) {
        for (int k = 0; k < caminho.size() - 1; k++) {
            int atual = caminho.get(k);
            int proxima = caminho.get(k + 1);
            if ((atual == a && proxima == b) || (atual == b && proxima == a)) {
                return true;
            }
        }
        return false;
    }

    // Integração = azul-escuro; senão, a cor da única linha da estação
    private Color corDaEstacao(Estacao estacao) {
        if (estacao.getLinhas().isEmpty()) {
            return Color.GRAY;
        }
        if (estacao.isIntegracao()) {
            return COR_INTEGRACAO;
        }
        return switch (estacao.getLinhas().get(0)) {
            case "Azul" -> COR_AZUL;
            case "Verde" -> COR_VERDE;
            case "Amarela" -> COR_AMARELA;
            case "Vermelha" -> COR_VERMELHA;
            default -> Color.GRAY;
        };
    }

    // ===== Legenda das cores (static: qualquer tela pode usar sem criar um PainelGrafo) =====

    public static HBox criarLegenda() {
        HBox legenda = new HBox(20,
                criarItemLegenda("Azul", COR_AZUL),
                criarItemLegenda("Verde", COR_VERDE),
                criarItemLegenda("Amarela", COR_AMARELA),
                criarItemLegenda("Vermelha", COR_VERMELHA),
                criarItemLegenda("Integração", COR_INTEGRACAO));
        legenda.setAlignment(Pos.CENTER);
        return legenda;
    }

    private static HBox criarItemLegenda(String texto, Color cor) {
        Circle marcador = new Circle(7, Color.WHITE);
        marcador.setStroke(cor);
        marcador.setStrokeWidth(3);

        HBox item = new HBox(6, marcador, new Label(texto));
        item.setAlignment(Pos.CENTER_LEFT);
        return item;
    }
}
