package br.ucsal.trilhas;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.PolylineOptions;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/**
 * Consulta de uma trilha: desenha no mapa o trajeto realizado (polilinha)
 * e mostra início, velocidades, distância e duração.
 */
public class VisualizarTrilhaActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private long trilhaId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_visualizar_trilha);

        // Id da trilha escolhida na tela Consultar Trilhas
        trilhaId = getIntent().getLongExtra("trilha_id", 0);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map_visualizar);
        mapFragment.getMapAsync(this);
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;

        // Respeita o tipo de mapa da tela de Configuração
        boolean satelite = getSharedPreferences("configuracoes", MODE_PRIVATE)
                .getBoolean("satelite", false);
        mMap.setMapType(satelite ? GoogleMap.MAP_TYPE_SATELLITE : GoogleMap.MAP_TYPE_NORMAL);
        mMap.getUiSettings().setZoomControlsEnabled(true);

        TrilhasDB trilhasDB = new TrilhasDB(this);

        // Busca os dados da trilha
        Trilha trilha = null;
        for (Trilha t : trilhasDB.recuperarTrilhas()) {
            if (t.id == trilhaId) trilha = t;
        }

        // Desenha o percurso com uma polilinha (slide "Desenhando no Mapa")
        ArrayList<Waypoint> waypoints = trilhasDB.recuperarWaypoints(trilhaId);
        trilhasDB.close();

        PolylineOptions percurso = new PolylineOptions().width(10).color(0xFF2E7D32);
        for (Waypoint w : waypoints) {
            percurso.add(new LatLng(w.getLatitude(), w.getLongitude()));
        }
        mMap.addPolyline(percurso);

        // Centraliza a câmera no início do percurso
        if (!waypoints.isEmpty()) {
            Waypoint primeiro = waypoints.get(0);
            mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(
                    new LatLng(primeiro.getLatitude(), primeiro.getLongitude()), 16));
        }

        // Informações em texto sobre o mapa
        if (trilha != null) {
            long duracaoSeg = (trilha.fim - trilha.inicio) / 1000;
            String texto = trilha.nome + "\n"
                    + "Início: " + new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
                    .format(new Date(trilha.inicio)) + "\n"
                    + String.format(Locale.getDefault(), "Velocidade média: %.1f km/h\n", trilha.velocidadeMedia)
                    + String.format(Locale.getDefault(), "Velocidade máxima: %.1f km/h\n", trilha.velocidadeMaxima)
                    + String.format(Locale.getDefault(), "Distância: %.0f m\n", trilha.distancia)
                    + String.format(Locale.getDefault(), "Duração: %02d:%02d:%02d",
                    duracaoSeg / 3600, (duracaoSeg % 3600) / 60, duracaoSeg % 60);
            TextView textDados = findViewById(R.id.textView_dados_trilha);
            textDados.setText(texto);
        }
    }
}
