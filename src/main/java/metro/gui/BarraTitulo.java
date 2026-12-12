package metro.gui;

import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.Screen;
import javafx.stage.Stage;

public class BarraTitulo extends HBox {

    private final Stage palco;

    // Posição do mouse ao clicar na barra, usada para arrastar a janela
    private double mouseX;
    private double mouseY;

    // Guarda o tamanho antes de maximizar, para poder voltar
    private boolean maximizado = false;
    private double xAnterior;
    private double yAnterior;
    private double larguraAnterior;
    private double alturaAnterior;

    public BarraTitulo(Stage palco) {
        this.palco = palco;
        getStyleClass().add("barra-titulo");

        ImageView icone = new ImageView(new Image(getClass().getResourceAsStream("/imagens/menu-topo.png")));
        icone.setFitHeight(22);
        icone.setPreserveRatio(true);

        Label titulo = new Label("Trilhus - Metrô de São Paulo");
        titulo.getStyleClass().add("barra-titulo-texto");

        Region espaco = new Region();
        HBox.setHgrow(espaco, Priority.ALWAYS); // empurra os botões para a direita

        Button minimizar = criarBotaoJanela("–", () -> palco.setIconified(true));
        Button maximizar = criarBotaoJanela("□", this::alternarMaximizado);
        Button fechar = criarBotaoJanela("×", Platform::exit);
        fechar.getStyleClass().add("botao-janela-fechar");

        getChildren().addAll(icone, titulo, espaco, minimizar, maximizar, fechar);

        configurarArraste();
    }

    private Button criarBotaoJanela(String simbolo, Runnable acao) {
        Button botao = new Button(simbolo);
        botao.getStyleClass().add("botao-janela");
        botao.setFocusTraversable(false);
        botao.setOnAction(evento -> acao.run());
        return botao;
    }

    // Sem a barra do sistema, a janela só se move se nós programarmos isso
    private void configurarArraste() {
        setOnMousePressed(evento -> {
            mouseX = evento.getSceneX();
            mouseY = evento.getSceneY();
        });

        setOnMouseDragged(evento -> {
            if (!maximizado) {
                palco.setX(evento.getScreenX() - mouseX);
                palco.setY(evento.getScreenY() - mouseY);
            }
        });
    }

    // Usa a área visível da tela, para não cobrir a barra de tarefas
    private void alternarMaximizado() {
        if (maximizado) {
            palco.setX(xAnterior);
            palco.setY(yAnterior);
            palco.setWidth(larguraAnterior);
            palco.setHeight(alturaAnterior);
        } else {
            xAnterior = palco.getX();
            yAnterior = palco.getY();
            larguraAnterior = palco.getWidth();
            alturaAnterior = palco.getHeight();

            Rectangle2D tela = Screen.getPrimary().getVisualBounds();
            palco.setX(tela.getMinX());
            palco.setY(tela.getMinY());
            palco.setWidth(tela.getWidth());
            palco.setHeight(tela.getHeight());
        }
        maximizado = !maximizado;
    }
}
