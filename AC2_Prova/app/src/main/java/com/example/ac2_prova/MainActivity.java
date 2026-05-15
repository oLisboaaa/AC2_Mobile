package com.example.ac2_prova;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    // Views do formulario
    private EditText etTitulo, etAutor, etAno;
    private Spinner spinnerGenero, spinnerStatus, spinnerFiltro;
    private CheckBox checkFavorito;
    private Button btnSalvar, btnLimpar, btnFavoritos;
    private ListView listViewLivros;
    private TextView tvTotal;

    // Firebase
    private FirebaseFirestore db;

    // Listas de dados
    private ArrayList<Livro> listaTodos;    // todos os livros vindos do Firebase
    private ArrayList<Livro> listaFiltrada; // livros exibidos apos filtro
    private ArrayList<String> listaStrings; // textos exibidos no ListView
    private ArrayAdapter<String> adapter;

    // Controle de edicao
    private String idEmEdicao = null;
    private boolean mostrandoFavoritos = false;

    // Dados dos Spinners
    private String[] generos       = {"Romance", "Fantasia", "Terror", "Ficcao Cientifica", "Biografia"};
    private String[] statusOpcoes  = {"Quero ler", "Lendo", "Concluido"};
    private String[] generosFiltro = {"Todos", "Romance", "Fantasia", "Terror", "Ficcao Cientifica", "Biografia"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Inicializa a conexao com o Firestore
        db = FirebaseFirestore.getInstance();

        inicializarViews();
        configurarSpinners();
        configurarEventos();
        carregarLivros();
    }

    // --- INICIALIZACAO ---

    private void inicializarViews() {
        etTitulo       = findViewById(R.id.etTitulo);
        etAutor        = findViewById(R.id.etAutor);
        etAno          = findViewById(R.id.etAno);
        spinnerGenero  = findViewById(R.id.spinnerGenero);
        spinnerStatus  = findViewById(R.id.spinnerStatus);
        spinnerFiltro  = findViewById(R.id.spinnerFiltro);
        checkFavorito  = findViewById(R.id.checkFavorito);
        btnSalvar      = findViewById(R.id.btnSalvar);
        btnLimpar      = findViewById(R.id.btnLimpar);
        btnFavoritos   = findViewById(R.id.btnFavoritos);
        listViewLivros = findViewById(R.id.listViewLivros);
        tvTotal        = findViewById(R.id.tvTotal);

        listaTodos    = new ArrayList<>();
        listaFiltrada = new ArrayList<>();
        listaStrings  = new ArrayList<>();

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, listaStrings);
        listViewLivros.setAdapter(adapter);
    }

    private void configurarSpinners() {
        ArrayAdapter<String> adGenero = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, generos);
        adGenero.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerGenero.setAdapter(adGenero);

        ArrayAdapter<String> adStatus = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, statusOpcoes);
        adStatus.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStatus.setAdapter(adStatus);

        ArrayAdapter<String> adFiltro = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, generosFiltro);
        adFiltro.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFiltro.setAdapter(adFiltro);
    }

    private void configurarEventos() {

        // Botao Salvar / Atualizar
        btnSalvar.setOnClickListener(v -> {
            if (validarCampos()) {
                if (idEmEdicao == null) {
                    inserirLivro();
                } else {
                    atualizarLivro();
                }
            }
        });

        // Botao Limpar
        btnLimpar.setOnClickListener(v -> limparFormulario());

        // Clique curto: carrega o livro para edicao
        listViewLivros.setOnItemClickListener((parent, view, position, id) -> {
            Livro livro = listaFiltrada.get(position);
            carregarParaEdicao(livro);
        });

        // Clique longo: exclui o livro
        listViewLivros.setOnItemLongClickListener((parent, view, position, id) -> {
            Livro livro = listaFiltrada.get(position);
            excluirLivro(livro);
            return true;
        });

        // Filtro por genero via Spinner
        spinnerFiltro.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                aplicarFiltros();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Extra 1: botao de favoritos
        btnFavoritos.setOnClickListener(v -> {
            mostrandoFavoritos = !mostrandoFavoritos;
            if (mostrandoFavoritos) {
                btnFavoritos.setText("Mostrar Todos");
            } else {
                btnFavoritos.setText("So Favoritos");
            }
            aplicarFiltros();
        });
    }

    // --- FIREBASE: CRUD ---

    // READ - busca todos os livros do Firestore
    private void carregarLivros() {
        db.collection("livros")
                .get()
                .addOnSuccessListener(query -> {
                    listaTodos.clear();
                    for (QueryDocumentSnapshot doc : query) {
                        Livro l = doc.toObject(Livro.class);
                        l.setId(doc.getId()); // salva o ID do documento Firestore no objeto
                        listaTodos.add(l);
                    }
                    aplicarFiltros();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Erro ao carregar: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // CREATE - insere novo livro no Firestore
    private void inserirLivro() {
        Livro livro = obterLivroDoFormulario();
        db.collection("livros")
                .add(livro)
                .addOnSuccessListener(doc -> {
                    Toast.makeText(this, "Livro salvo!", Toast.LENGTH_SHORT).show();
                    limparFormulario();
                    carregarLivros();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Erro ao salvar: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // UPDATE - atualiza livro existente no Firestore pelo ID do documento
    private void atualizarLivro() {
        Livro livro = obterLivroDoFormulario();
        db.collection("livros").document(idEmEdicao)
                .set(livro)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Livro atualizado!", Toast.LENGTH_SHORT).show();
                    limparFormulario();
                    carregarLivros();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Erro ao atualizar: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // DELETE - exclui livro do Firestore pelo ID do documento
    private void excluirLivro(Livro livro) {
        db.collection("livros").document(livro.getId())
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Livro excluido!", Toast.LENGTH_SHORT).show();
                    // Se estava editando esse livro, limpa o formulario
                    if (livro.getId().equals(idEmEdicao)) {
                        limparFormulario();
                    }
                    carregarLivros();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Erro ao excluir: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // --- FILTROS E LISTAGEM ---

    // Aplica filtro de genero e de favoritos sobre a listaTodos
    private void aplicarFiltros() {
        String generoSelecionado = generosFiltro[spinnerFiltro.getSelectedItemPosition()];

        listaFiltrada.clear();
        listaStrings.clear();

        for (Livro l : listaTodos) {
            boolean passaGenero   = generoSelecionado.equals("Todos") || l.getGenero().equals(generoSelecionado);
            boolean passaFavorito = !mostrandoFavoritos || l.isFavorito();

            if (passaGenero && passaFavorito) {
                listaFiltrada.add(l);
                listaStrings.add(
                        l.getTitulo() + " - " + l.getAutor()
                                + "\n" + l.getGenero() + " | " + l.getAno() + " | " + l.getStatus()
                                + (l.isFavorito() ? " | Favorito" : "")
                );
            }
        }

        adapter.notifyDataSetChanged();

        // Extra 2: exibe quantidade total de livros cadastrados
        tvTotal.setText("Total: " + listaTodos.size() + " livros");
    }

    // --- FORMULARIO ---

    private boolean validarCampos() {
        String titulo = etTitulo.getText().toString().trim();
        String autor  = etAutor.getText().toString().trim();
        String ano    = etAno.getText().toString().trim();

        if (titulo.isEmpty()) {
            etTitulo.setError("Titulo obrigatorio");
            etTitulo.requestFocus();
            return false;
        }
        if (autor.isEmpty()) {
            etAutor.setError("Autor obrigatorio");
            etAutor.requestFocus();
            return false;
        }
        if (ano.isEmpty()) {
            etAno.setError("Ano obrigatorio");
            etAno.requestFocus();
            return false;
        }
        return true;
    }

    private Livro obterLivroDoFormulario() {
        Livro livro = new Livro();
        livro.setTitulo(etTitulo.getText().toString().trim());
        livro.setAutor(etAutor.getText().toString().trim());
        livro.setGenero(spinnerGenero.getSelectedItem().toString());
        livro.setAno(etAno.getText().toString().trim());
        livro.setStatus(spinnerStatus.getSelectedItem().toString());
        livro.setFavorito(checkFavorito.isChecked());
        return livro;
    }

    private void carregarParaEdicao(Livro livro) {
        idEmEdicao = livro.getId();
        etTitulo.setText(livro.getTitulo());
        etAutor.setText(livro.getAutor());
        etAno.setText(livro.getAno());
        checkFavorito.setChecked(livro.isFavorito());

        // Posiciona o Spinner de genero no valor correto
        for (int i = 0; i < generos.length; i++) {
            if (generos[i].equals(livro.getGenero())) {
                spinnerGenero.setSelection(i);
                break;
            }
        }

        // Posiciona o Spinner de status no valor correto
        for (int i = 0; i < statusOpcoes.length; i++) {
            if (statusOpcoes[i].equals(livro.getStatus())) {
                spinnerStatus.setSelection(i);
                break;
            }
        }

        btnSalvar.setText("Atualizar");
        Toast.makeText(this, "Editando: " + livro.getTitulo(), Toast.LENGTH_SHORT).show();
    }

    private void limparFormulario() {
        etTitulo.setText("");
        etAutor.setText("");
        etAno.setText("");
        spinnerGenero.setSelection(0);
        spinnerStatus.setSelection(0);
        checkFavorito.setChecked(false);
        idEmEdicao = null;
        btnSalvar.setText("Salvar");
    }
}