package ru.mirea.datacenter.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;


import ru.mirea.datacenter.android.R;
import ru.mirea.datacenter.android.model.VpsDto.NoteRequest;
import ru.mirea.datacenter.android.model.VpsDto.NoteView;
import ru.mirea.datacenter.android.model.VpsDto.VpsView;
import ru.mirea.datacenter.android.ui.adapter.SimpleListAdapter;
import ru.mirea.datacenter.android.util.Formatters;
import ru.mirea.datacenter.android.util.UiUtil;

public class VpsDetailActivity extends BaseActivity {

    public static final String EXTRA_ID = "id";

    private String vpsId;
    private VpsView vps;
    private LinearLayout fields;
    private TextView textTitle;
    private TextView textArchived;
    private TextView textNotesEmpty;
    private Button buttonEdit;
    private Button buttonArchive;
    private Button buttonRestore;
    private Button buttonDelete;
    private Button buttonAddNote;
    private SimpleListAdapter<NoteView> notesAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) {
            return;
        }
        setContentView(R.layout.activity_vps_detail);
        setTitle(R.string.title_vps_detail);
        enableBack();
        vpsId = getIntent().getStringExtra(EXTRA_ID);

        fields = findViewById(R.id.fields);
        textTitle = findViewById(R.id.textTitle);
        textArchived = findViewById(R.id.textArchived);
        textNotesEmpty = findViewById(R.id.textNotesEmpty);
        buttonEdit = findViewById(R.id.buttonEdit);
        buttonArchive = findViewById(R.id.buttonArchive);
        buttonRestore = findViewById(R.id.buttonRestore);
        buttonDelete = findViewById(R.id.buttonDelete);
        buttonAddNote = findViewById(R.id.buttonAddNote);

        RecyclerView recycler = findViewById(R.id.recyclerNotes);
        notesAdapter = new SimpleListAdapter<>(R.layout.item_note, this::bindNote, this::onNoteClick);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(notesAdapter);

        buttonEdit.setOnClickListener(v -> {
            Intent intent = new Intent(this, VpsFormActivity.class);
            intent.putExtra(VpsFormActivity.EXTRA_ID, vpsId);
            startActivity(intent);
        });
        buttonArchive.setOnClickListener(v -> UiUtil.confirm(this, "Архивировать сервер?", this::archive));
        buttonRestore.setOnClickListener(v -> restore());
        buttonDelete.setOnClickListener(v -> UiUtil.confirm(this,
                "Удалить сервер безвозвратно? Это действие нельзя отменить.", this::deletePermanently));
        buttonAddNote.setOnClickListener(v -> showNoteDialog(null));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isFinishing() || !session().isLoggedIn()) {
            return;
        }
        loadVps();
        loadNotes();
    }

    private void loadVps() {
        api().getVps(vpsId).enqueue(cb(
                result -> {
                    vps = result;
                    render();
                },
                (message, code) -> {
                    toast(message);
                    if (code == 404) {
                        finish();
                    }
                }));
    }

    private void loadNotes() {
        api().notes(vpsId).enqueue(cb(list -> {
            notesAdapter.setItems(list);
            textNotesEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        }));
    }

    private void render() {
        textTitle.setText(vps.name);
        textArchived.setVisibility(vps.archived ? View.VISIBLE : View.GONE);
        fields.removeAllViews();
        UiUtil.addKeyValue(fields, "Код", vps.externalId);
        UiUtil.addKeyValue(fields, "ОС", vps.os);
        UiUtil.addKeyValue(fields, "Статус", Formatters.status(vps.status));
        UiUtil.addKeyValue(fields, "Число ядер", String.valueOf(vps.coreCount));
        UiUtil.addKeyValue(fields, "Резервное копирование", Formatters.yesNo(vps.backupEnabled));
        UiUtil.addKeyValue(fields, "Риск", Formatters.risk(vps.risk));
        UiUtil.addKeyValue(fields, "Дата-центр", vps.dataCenter == null ? "—" : vps.dataCenter.name);
        UiUtil.addKeyValue(fields, "Теги", vps.tags.isEmpty() ? "—" : Formatters.joinTags(vps.tags));
        UiUtil.addKeyValue(fields, "Создан", Formatters.date(vps.createdAt));
        UiUtil.addKeyValue(fields, "Изменён", Formatters.date(vps.updatedAt));
        UiUtil.addKeyValue(fields, "Версия записи", String.valueOf(vps.version));

        boolean canEdit = session().canEdit();
        buttonEdit.setVisibility(canEdit && !vps.archived ? View.VISIBLE : View.GONE);
        buttonArchive.setVisibility(canEdit && !vps.archived ? View.VISIBLE : View.GONE);
        buttonRestore.setVisibility(canEdit && vps.archived ? View.VISIBLE : View.GONE);
        buttonDelete.setVisibility(session().isAdmin() && vps.archived ? View.VISIBLE : View.GONE);
        buttonAddNote.setVisibility(canEdit ? View.VISIBLE : View.GONE);
    }

    private void archive() {
        api().archiveVps(vpsId).enqueue(cb(body -> {
            toast("Сервер отправлен в архив");
            loadVps();
        }));
    }

    private void restore() {
        api().restoreVps(vpsId).enqueue(cb(result -> {
            toast("Сервер восстановлен");
            loadVps();
        }));
    }

    private void deletePermanently() {
        api().deleteVps(vpsId).enqueue(cb(body -> {
            toast("Сервер удалён");
            finish();
        }));
    }

    private void bindNote(View view, NoteView note) {
        ((TextView) view.findViewById(R.id.textNote)).setText(note.text);
        ((TextView) view.findViewById(R.id.textMeta)).setText(note.author + " · " + Formatters.date(note.createdAt));
        view.findViewById(R.id.textPinned).setVisibility(note.pinned ? View.VISIBLE : View.GONE);
    }

    private void onNoteClick(final NoteView note) {
        if (!session().canEdit()) {
            return;
        }
        String[] actions = {"Изменить", note.pinned ? "Открепить" : "Закрепить", "Удалить"};
        new AlertDialog.Builder(this)
                .setItems(actions, (d, which) -> {
                    if (which == 0) {
                        showNoteDialog(note);
                    } else if (which == 1) {
                        api().updateNote(vpsId, note.id, new NoteRequest(note.text, !note.pinned))
                                .enqueue(cb(result -> loadNotes()));
                    } else {
                        UiUtil.confirm(this, "Удалить заметку?", () ->
                                api().deleteNote(vpsId, note.id).enqueue(cb(body -> loadNotes())));
                    }
                })
                .show();
    }

    private void showNoteDialog(final NoteView existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_note, null);
        final EditText inputNote = view.findViewById(R.id.inputNote);
        final CheckBox checkPinned = view.findViewById(R.id.checkPinned);
        if (existing != null) {
            inputNote.setText(existing.text);
            checkPinned.setChecked(existing.pinned);
        }
        new AlertDialog.Builder(this)
                .setTitle(existing == null ? "Новая заметка" : "Изменить заметку")
                .setView(view)
                .setPositiveButton("Сохранить", (d, w) -> {
                    String text = inputNote.getText().toString().trim();
                    if (text.isEmpty() || text.length() > 2000) {
                        toast("Текст заметки: от 1 до 2000 символов");
                        return;
                    }
                    NoteRequest request = new NoteRequest(text, checkPinned.isChecked());
                    if (existing == null) {
                        api().createNote(vpsId, request).enqueue(cb(result -> loadNotes()));
                    } else {
                        api().updateNote(vpsId, existing.id, request).enqueue(cb(result -> loadNotes()));
                    }
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

}
