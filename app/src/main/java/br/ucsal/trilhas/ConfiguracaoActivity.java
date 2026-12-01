package br.ucsal.trilhas;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Tela de Configuração: tipo de mapa (vetorial ou satélite) e forma de navegação
 * (North Up ou Course Up). As opções ficam salvas em SharedPreferences.
 */
public class ConfiguracaoActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_configuracao);

        RadioGroup radioTipoMapa = findViewById(R.id.radioGroup_tipo_mapa);
        RadioGroup radioNavegacao = findViewById(R.id.radioGroup_navegacao);
        SharedPreferences prefs = getSharedPreferences("configuracoes", MODE_PRIVATE);

        // Mostra as opções já salvas (padrão: vetorial e North Up)
        if (prefs.getBoolean("satelite", false)) radioTipoMapa.check(R.id.radio_satelite);
        else radioTipoMapa.check(R.id.radio_vetorial);

        if (prefs.getBoolean("course_up", false)) radioNavegacao.check(R.id.radio_course_up);
        else radioNavegacao.check(R.id.radio_north_up);

        Button buttonSalvar = findViewById(R.id.button_salvar);
        buttonSalvar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                prefs.edit()
                        .putBoolean("satelite", radioTipoMapa.getCheckedRadioButtonId() == R.id.radio_satelite)
                        .putBoolean("course_up", radioNavegacao.getCheckedRadioButtonId() == R.id.radio_course_up)
                        .apply();
                Toast.makeText(ConfiguracaoActivity.this, "Configurações salvas", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }
}
