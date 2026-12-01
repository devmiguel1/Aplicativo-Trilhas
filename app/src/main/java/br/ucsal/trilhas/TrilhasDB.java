package br.ucsal.trilhas;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;

/**
 * Banco de dados com duas tabelas:
 *  - trilha:    nome, início, fim, velocidade média, velocidade máxima e distância
 *  - waypoints: posições do usuário ao longo do percurso (ligadas à trilha por trilha_id)
 */
public class TrilhasDB extends SQLiteOpenHelper {
    private static final String DATABASE = "trilha_database";
    private static final int VERSION = 2; // versão 2: tabela trilha + coluna trilha_id

    public TrilhasDB(Context context) {
        super(context, DATABASE, null, VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE trilha(id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL," +
                "nome TEXT NOT NULL, inicio INTEGER NOT NULL, fim INTEGER," +
                "velocidade_media NUMERIC, velocidade_maxima NUMERIC, distancia NUMERIC);");

        db.execSQL("CREATE TABLE waypoints(id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL," +
                "trilha_id INTEGER," +
                "latitude NUMERIC NOT NULL,longitude NUMERIC NOT NULL,altitude NUMERIC NOT NULL);");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int i, int i1) {
        db.execSQL("DROP TABLE IF EXISTS waypoints");
        db.execSQL("DROP TABLE IF EXISTS trilha");
        onCreate(db);
    }

    // ---------------- Tabela trilha ----------------

    /** Cria a trilha ao iniciar o monitoramento e devolve o id gerado. */
    public long criarTrilha(String nome, long inicio) {
        ContentValues values = new ContentValues();
        values.put("nome", nome);
        values.put("inicio", inicio);
        return getWritableDatabase().insert("trilha", null, values);
    }

    /** Grava fim, velocidades e distância ao finalizar o monitoramento. */
    public void finalizarTrilha(long id, long fim, double velocidadeMedia,
                                double velocidadeMaxima, double distancia) {
        ContentValues values = new ContentValues();
        values.put("fim", fim);
        values.put("velocidade_media", velocidadeMedia);
        values.put("velocidade_maxima", velocidadeMaxima);
        values.put("distancia", distancia);
        getWritableDatabase().update("trilha", values, "id = " + id, null);
    }

    public void renomearTrilha(long id, String nome) {
        ContentValues values = new ContentValues();
        values.put("nome", nome);
        getWritableDatabase().update("trilha", values, "id = " + id, null);
    }

    /** Todas as trilhas, da mais recente para a mais antiga. */
    public ArrayList<Trilha> recuperarTrilhas() {
        ArrayList<Trilha> trilhas = new ArrayList<>();
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT id, nome, inicio, fim, velocidade_media, velocidade_maxima, distancia " +
                        "FROM trilha ORDER BY inicio DESC", null);
        while (cursor.moveToNext()) {
            Trilha trilha = new Trilha();
            trilha.id = cursor.getLong(0);
            trilha.nome = cursor.getString(1);
            trilha.inicio = cursor.getLong(2);
            trilha.fim = cursor.getLong(3);
            trilha.velocidadeMedia = cursor.getDouble(4);
            trilha.velocidadeMaxima = cursor.getDouble(5);
            trilha.distancia = cursor.getDouble(6);
            trilhas.add(trilha);
        }
        cursor.close();
        return trilhas;
    }

    /** Apaga uma trilha específica e seus pontos. */
    public void apagarTrilha(long id) {
        getWritableDatabase().execSQL("DELETE FROM waypoints WHERE trilha_id = " + id);
        getWritableDatabase().execSQL("DELETE FROM trilha WHERE id = " + id);
    }

    /** Apaga as trilhas iniciadas entre "de" e "ate" (milissegundos). */
    public void apagarTrilhasNoIntervalo(long de, long ate) {
        getWritableDatabase().execSQL("DELETE FROM waypoints WHERE trilha_id IN " +
                "(SELECT id FROM trilha WHERE inicio BETWEEN " + de + " AND " + ate + ")");
        getWritableDatabase().execSQL("DELETE FROM trilha WHERE inicio BETWEEN " + de + " AND " + ate);
    }

    /** Apaga todas as trilhas e seus pontos. */
    public void apagarTodasTrilhas() {
        getWritableDatabase().execSQL("DELETE FROM waypoints");
        getWritableDatabase().execSQL("DELETE FROM trilha");
    }

    // ---------------- Tabela waypoints ----------------

    /** Registra um ponto da trilha (igual ao slide 19, mais o trilha_id). */
    public void registrarWaypoint(long trilhaId, Waypoint waypoint) {
        ContentValues values = new ContentValues();
        values.put("trilha_id", trilhaId);
        values.put("latitude", waypoint.getLatitude());
        values.put("longitude", waypoint.getLongitude());
        values.put("altitude", waypoint.getAltitude());
        getWritableDatabase().insert("waypoints", null, values);
    }

    /** Pontos de uma trilha, na ordem do percurso (igual ao slide 22, filtrando a trilha). */
    public ArrayList<Waypoint> recuperarWaypoints(long trilhaId) {
        ArrayList<Waypoint> waypoints = new ArrayList<>();
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT id, latitude, longitude, altitude FROM waypoints " +
                        "WHERE trilha_id = " + trilhaId + " ORDER BY id", null);
        while (cursor.moveToNext()) {
            Waypoint waypoint = new Waypoint();
            waypoint.setId(cursor.getLong(0));
            waypoint.setLatitude(cursor.getDouble(1));
            waypoint.setLongitude(cursor.getDouble(2));
            waypoint.setAltitude(cursor.getDouble(3));
            waypoints.add(waypoint);
        }
        cursor.close();
        return waypoints;
    }
}
