package metro.gui;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class Componentes {

    // Cabeçalho padrão das telas internas: botão voltar + título + subtítulo
    public static HBox criarCabecalho(String titulo, String subtitulo, Runnable aoVoltar) {
        Button voltar = new Button("←  Voltar");
        voltar.getStyleClass().add("botao-voltar");
        voltar.setOnAction(evento -> aoVoltar.run());

        Label rotuloTitulo = new Label(titulo);
        rotuloTitulo.getStyleClass().add("tela-titulo");

        Label rotuloSubtitulo = new Label(subtitulo);
        rotuloSubtitulo.getStyleClass().add("tela-subtitulo");

        HBox cabecalho = new HBox(20, voltar, new VBox(2, rotuloTitulo, rotuloSubtitulo));
        cabecalho.getStyleClass().add("tela-cabecalho");
        return cabecalho;
    }

    // Título de um cartão branco (painel)
    public static Label criarTituloPainel(String texto) {
        Label titulo = new Label(texto);
        titulo.getStyleClass().add("painel-titulo");
        return titulo;
    }
}
