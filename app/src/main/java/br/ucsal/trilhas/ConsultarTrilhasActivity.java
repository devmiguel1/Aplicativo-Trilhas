package br.ucsal.trilhas;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/**
 * Tela Consultar Trilhas: lista as trilhas registradas e permite
 * visualizar no mapa, editar o nome ou apagar (uma, por intervalo ou todas).
 */
public class ConsultarTrilhasActivity extends AppCompatActivity {

    private TrilhasDB trilhasDB;
    private ArrayList<Trilha> trilhas;
    private ListView listView;
    private final SimpleDateFormat formatoData =
            new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_consultar_trilhas);

        trilhasDB = new TrilhasDB(this);
        listView = findViewById(R.id.listView_trilhas);

        // Toque em uma trilha: mostra as opções
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                mostrarOpcoes(trilhas.get(position));
            }
        });

        Button buttonApagarIntervalo = findViewById(R.id.button_apagar_intervalo);
        buttonApagarIntervalo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                apagarIntervalo();
            }
        });

        Button buttonApagarTodas = findViewById(R.id.button_apagar_todas);
        buttonApagarTodas.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                new AlertDialog.Builder(ConsultarTrilhasActivity.this)
                        .setMessage("Apagar todas as trilhas?")
                        .setPositiveButton("Apagar", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                trilhasDB.apagarTodasTrilhas();
                                carregarLista();
                            }
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        carregarLista(); // recarrega sempre que a tela volta a aparecer
    }

    /** Busca as trilhas no banco e mostra na lista. */
    private void carregarLista() {
        trilhas = trilhasDB.recuperarTrilhas();
        ArrayList<String> itens = new ArrayList<>();
        SimpleDateFormat formato = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
        for (Trilha t : trilhas) {
            itens.add(t.nome + "\n" + formato.format(new Date(t.inicio))
                    + String.format(Locale.getDefault(), "  -  %.0f m", t.distancia));
        }
        listView.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, itens));
        if (trilhas.isEmpty()) {
            Toast.makeText(this, "Nenhuma trilha registrada", Toast.LENGTH_SHORT).show();
        }
    }

    /** Opções da trilha selecionada: consultar, editar ou apagar. */
    private void mostrarOpcoes(Trilha trilha) {
        String[] opcoes = {"Consultar no mapa", "Editar nome", "Apagar"};
        new AlertDialog.Builder(this)
                .setTitle(trilha.nome)
                .setItems(opcoes, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            Intent i = new Intent(getApplicationContext(), VisualizarTrilhaActivity.class);
                            i.putExtra("trilha_id", trilha.id);
                            startActivity(i);
                        } else if (which == 1) {
                            editarNome(trilha);
                        } else {
                            trilhasDB.apagarTrilha(trilha.id);
                            carregarLista();
                        }
                    }
                })
                .show();
    }

    /** Caixa de diálogo para alterar o nome da trilha. */
    private void editarNome(Trilha trilha) {
        EditText campoNome = new EditText(this);
        campoNome.setText(trilha.nome);
        new AlertDialog.Builder(this)
                .setTitle("Editar nome")
                .setView(campoNome)
                .setPositiveButton("Salvar", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String nome = campoNome.getText().toString().trim();
                        if (!nome.isEmpty()) {
                            trilhasDB.renomearTrilha(trilha.id, nome);
                            carregarLista();
                        }
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /** Pede duas datas (dd/mm/aaaa) e apaga as trilhas iniciadas nesse período. */
    private void apagarIntervalo() {
        EditText campoDe = new EditText(this);
        campoDe.setHint("Data inicial (dd/mm/aaaa)");
        campoDe.setInputType(InputType.TYPE_CLASS_DATETIME);
        EditText campoAte = new EditText(this);
        campoAte.setHint("Data final (dd/mm/aaaa)");
        campoAte.setInputType(InputType.TYPE_CLASS_DATETIME);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 16, 48, 0);
        layout.addView(campoDe);
        layout.addView(campoAte);

        new AlertDialog.Builder(this)
                .setTitle("Apagar trilhas do período")
                .setView(layout)
                .setPositiveButton("Apagar", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        try {
                            long de = formatoData.parse(campoDe.getText().toString()).getTime();
                            // até o fim do dia final (+ 1 dia - 1 ms)
                            long ate = formatoData.parse(campoAte.getText().toString()).getTime()
                                    + 24L * 60 * 60 * 1000 - 1;
                            trilhasDB.apagarTrilhasNoIntervalo(de, ate);
                            carregarLista();
                        } catch (Exception e) {
                            Toast.makeText(ConsultarTrilhasActivity.this,
                                    "Data inválida. Use dd/mm/aaaa", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        trilhasDB.close();
    }
}
