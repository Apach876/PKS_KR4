package ru.mirea.datacenter.android.model;

import java.util.ArrayList;
import java.util.List;

public class ApiError {
    public String message;
    public List<FieldProblem> errors = new ArrayList<>();

    public static class FieldProblem {
        public String field;
        public String message;
    }
}
