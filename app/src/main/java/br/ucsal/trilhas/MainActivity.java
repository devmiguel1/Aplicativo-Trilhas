package br.ucsal.trilhas;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Tela principal: cada botão abre uma das atividades do aplicativo (slide 3 de Google Maps).
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button buttonRegistrar = findViewById(R.id.button_registrar);
        buttonRegistrar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(getApplicationContext(), RegistrarTrilhaActivity.class);
                startActivity(i);
            }
        });

        Button buttonConsultar = findViewById(R.id.button_consultar);
        buttonConsultar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(getApplicationContext(), ConsultarTrilhasActivity.class);
                startActivity(i);
            }
        });

        Button buttonConfiguracao = findViewById(R.id.button_configuracao);
        buttonConfiguracao.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(getApplicationContext(), ConfiguracaoActivity.class);
                startActivity(i);
            }
        });
    }
}
