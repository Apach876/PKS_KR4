package ru.mirea.datacenter.android.model;

import java.util.ArrayList;
import java.util.List;

public final class VpsDto {

    private VpsDto() {
    }

    public static class DcRef {
        public String id;
        public String name;
    }

    public static class VpsView {
        public String id;
        public String externalId;
        public String name;
        public String os;
        public String status;
        public int coreCount;
        public boolean backupEnabled;
        public String risk;
        public DcRef dataCenter;
        public List<String> tags = new ArrayList<>();
        public String createdAt;
        public String updatedAt;
        public Long version;
        public boolean archived;
    }

    public static class VpsRequest {
        public String externalId;
        public String name;
        public String os;
        public String status;
        public Integer coreCount;
        public Boolean backupEnabled;
        public String dataCenterId;
        public List<String> tags = new ArrayList<>();
        public Long version;
    }

    public static class NoteView {
        public String id;
        public String text;
        public boolean pinned;
        public String author;
        public String createdAt;
        public String updatedAt;
    }

    public static class NoteRequest {
        public String text;
        public boolean pinned;

        public NoteRequest(String text, boolean pinned) {
            this.text = text;
            this.pinned = pinned;
        }
    }

    public static class BulkRequest {
        public List<String> ids;
        public String action;
        public String value;

        public BulkRequest(List<String> ids, String action, String value) {
            this.ids = ids;
            this.action = action;
            this.value = value;
        }
    }

    public static class BulkFailure {
        public String id;
        public String message;
    }

    public static class BulkResult {
        public List<String> succeeded = new ArrayList<>();
        public List<BulkFailure> failed = new ArrayList<>();
    }

    public static class RowError {
        public int row;
        public String message;
    }

    public static class ImportPreview {
        public String importId;
        public int validRows;
        public int invalidRows;
        public List<RowError> errors = new ArrayList<>();
    }

    public static class ImportApplyRequest {
        public String importId;
        public String mode;

        public ImportApplyRequest(String importId, String mode) {
            this.importId = importId;
            this.mode = mode;
        }
    }

    public static class ImportResult {
        public int created;
        public int updated;
        public int skipped;
    }
}
