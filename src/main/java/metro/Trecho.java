package metro;

public class Trecho {

    private String origem;
    private String destino;
    private double distanciaKm;

    public Trecho(String origem, String destino, double distanciaKm) {
        this.origem = origem;
        this.destino = destino;
        this.distanciaKm = distanciaKm;
    }

    public String getOrigem() {
        return origem;
    }

    public String getDestino() {
        return destino;
    }

    public double getDistanciaKm() {
        return distanciaKm;
    }
}
