package br.ucsal.trilhas;

import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;
import android.widget.Chronometer;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.CameraPosition;
import com.google.android.gms.maps.model.Circle;
import com.google.android.gms.maps.model.CircleOptions;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Tela Registrar Trilha: mostra a posição do usuário no mapa e, quando a trilha
 * está sendo registrada, grava os pontos no banco e calcula velocidade, tempo e distância.
 */
public class RegistrarTrilhaActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final int REQUEST_LOCATION_UPDATES = 1;

    // Mapa e configurações
    private GoogleMap mMap;
    private boolean courseUp;
    private Marker marcador;      // marcador personalizado do usuário
    private Circle circulo;       // círculo de acurácia
    private long ultimoToqueNoMapa = 0;          // quando o usuário mexeu no mapa por último
    private boolean primeiraLocalizacao = true;  // para dar o zoom inicial só uma vez

    // API de localização (slides de Localização)
    private FusedLocationProviderClient fusedLocationProviderClient;
    private LocationCallback locationCallback;

    // Dados da trilha
    private TrilhasDB trilhasDB;
    private boolean registrando = false;
    private long trilhaId;
    private long inicio;
    private double distancia;          // metros
    private double velocidadeMaxima;   // km/h
    private Location ultimaLocation;

    // Componentes da tela
    private TextView textVelocidade, textVelocidadeMaxima, textDistancia;
    private Chronometer cronometro;
    private Button buttonIniciarFinalizar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registrar_trilha);

        trilhasDB = new TrilhasDB(this);

        textVelocidade = findViewById(R.id.textView_velocidade);
        textVelocidadeMaxima = findViewById(R.id.textView_velocidade_maxima);
        textDistancia = findViewById(R.id.textView_distancia);
        cronometro = findViewById(R.id.chronometer_trilha);
        buttonIniciarFinalizar = findViewById(R.id.button_iniciar_finalizar);
        atualizarPainel(0);

        buttonIniciarFinalizar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (registrando) finalizarTrilha();
                else iniciarTrilha();
            }
        });

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map_registrar);
        mapFragment.getMapAsync(this);
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;

        // Aplica as configurações escolhidas na tela de Configuração
        SharedPreferences prefs = getSharedPreferences("configuracoes", MODE_PRIVATE);
        if (prefs.getBoolean("satelite", false)) mMap.setMapType(GoogleMap.MAP_TYPE_SATELLITE);
        else mMap.setMapType(GoogleMap.MAP_TYPE_NORMAL);
        courseUp = prefs.getBoolean("course_up", false);

        mMap.getUiSettings().setCompassEnabled(true);
        mMap.getUiSettings().setZoomControlsEnabled(true);

        // Guarda o momento em que o usuário arrasta ou dá zoom no mapa com o dedo
        mMap.setOnCameraMoveStartedListener(new GoogleMap.OnCameraMoveStartedListener() {
            @Override
            public void onCameraMoveStarted(int reason) {
                if (reason == GoogleMap.OnCameraMoveStartedListener.REASON_GESTURE) {
                    ultimoToqueNoMapa = System.currentTimeMillis();
                }
            }
        });

        startLocationUpdates();
    }

    // ---------------- Localização (mesmo roteiro dos slides) ----------------

    private void startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(this);
            LocationRequest locationRequest =
                    new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000).build();
            locationCallback = new LocationCallback() {
                @Override
                public void onLocationResult(LocationResult locationResult) {
                    super.onLocationResult(locationResult);
                    novaLocalizacao(locationResult.getLastLocation());
                }
            };
            fusedLocationProviderClient.requestLocationUpdates(locationRequest, locationCallback, null);
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    REQUEST_LOCATION_UPDATES);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_LOCATION_UPDATES) {
            if (grantResults.length == 1 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startLocationUpdates();
            } else {
                Toast.makeText(this, "Sem permissão de localização", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }

    /** Chamado a cada nova localização recebida. */
    private void novaLocalizacao(Location location) {
        if (location == null || mMap == null) return;
        LatLng posicao = new LatLng(location.getLatitude(), location.getLongitude());

        // Marcador personalizado (imagem própria, res/drawable/marcador.png)
        if (marcador == null) {
            marcador = mMap.addMarker(new MarkerOptions()
                    .position(posicao)
                    .icon(BitmapDescriptorFactory.fromResource(R.drawable.marcador))
                    .anchor(0.5f, 0.5f)
                    .flat(true));   // gira junto com o mapa
        } else {
            marcador.setPosition(posicao);
        }
        marcador.setRotation(location.getBearing()); // seta aponta para o rumo

        // Círculo semitransparente com raio = acurácia (metros)
        if (circulo == null) {
            circulo = mMap.addCircle(new CircleOptions()
                    .center(posicao)
                    .radius(location.getAccuracy())
                    .strokeColor(0x802196F3)
                    .fillColor(0x302196F3));
        } else {
            circulo.setCenter(posicao);
            circulo.setRadius(location.getAccuracy());
        }

        // Câmera segue o usuário, mas espera 10 s depois que ele mexe no mapa,
        // e mantém o zoom escolhido por ele (só a 1ª vez usa zoom 17).
        // North Up -> bearing 0; Course Up -> bearing = rumo do usuário
        if (System.currentTimeMillis() - ultimoToqueNoMapa > 10000) {
            float zoom = primeiraLocalizacao ? 17 : mMap.getCameraPosition().zoom;
            primeiraLocalizacao = false;
            float bearing = courseUp ? location.getBearing() : 0;
            CameraPosition camera = new CameraPosition(posicao, zoom, 0, bearing);
            mMap.animateCamera(CameraUpdateFactory.newCameraPosition(camera));
        }

        // Velocidade instantânea: getSpeed() vem em m/s, * 3.6 = km/h
        double velocidade = location.getSpeed() * 3.6;

        if (registrando) {
            // Distância: soma a distância entre o ponto anterior e o atual
            if (ultimaLocation != null) distancia += ultimaLocation.distanceTo(location);
            ultimaLocation = location;

            if (velocidade > velocidadeMaxima) velocidadeMaxima = velocidade;

            // Grava o ponto do percurso no banco
            trilhasDB.registrarWaypoint(trilhaId, new Waypoint(location));
        }
        atualizarPainel(velocidade);
    }

    // ---------------- Início e fim da trilha ----------------

    private void iniciarTrilha() {
        inicio = System.currentTimeMillis();
        String nome = "Trilha " + new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                .format(new Date(inicio));   // o nome pode ser editado em Consultar Trilhas
        trilhaId = trilhasDB.criarTrilha(nome, inicio);

        distancia = 0;
        velocidadeMaxima = 0;
        ultimaLocation = null;
        registrando = true;

        cronometro.setBase(SystemClock.elapsedRealtime());
        cronometro.start();
        buttonIniciarFinalizar.setText(R.string.button_finalizar_trilha);
        atualizarPainel(0);
    }

    private void finalizarTrilha() {
        registrando = false;
        cronometro.stop();

        long fim = System.currentTimeMillis();
        double segundos = (fim - inicio) / 1000.0;
        // Velocidade média = distância / tempo (m/s), * 3.6 = km/h
        double velocidadeMedia = segundos > 0 ? (distancia / segundos) * 3.6 : 0;
        trilhasDB.finalizarTrilha(trilhaId, fim, velocidadeMedia, velocidadeMaxima, distancia);

        buttonIniciarFinalizar.setText(R.string.button_iniciar_trilha);
        Toast.makeText(this, "Trilha salva!", Toast.LENGTH_SHORT).show();
    }

    private void atualizarPainel(double velocidade) {
        textVelocidade.setText(String.format(Locale.getDefault(), "Velocidade: %.1f km/h", velocidade));
        textVelocidadeMaxima.setText(String.format(Locale.getDefault(), "Velocidade máxima: %.1f km/h", velocidadeMaxima));
        textDistancia.setText(String.format(Locale.getDefault(), "Distância: %.0f m", distancia));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Se sair da tela no meio da trilha, salva o que foi registrado
        if (registrando) finalizarTrilha();
        if (fusedLocationProviderClient != null)
            fusedLocationProviderClient.removeLocationUpdates(locationCallback);
        trilhasDB.close();
    }
}
