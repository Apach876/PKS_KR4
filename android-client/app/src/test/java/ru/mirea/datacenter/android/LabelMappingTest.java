package ru.mirea.datacenter.android;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.time.ZoneId;

import ru.mirea.datacenter.android.util.Formatters;
import ru.mirea.datacenter.android.util.Options;

public class LabelMappingTest {

    @Test
    public void mapsStatusRiskAndRoleToRussianLabels() {
        assertEquals("Работает", Formatters.status("RUNNING"));
        assertEquals("Остановлен", Formatters.status("STOPPED"));
        assertEquals("Высокий риск", Formatters.risk("HIGH"));
        assertEquals("Низкий риск", Formatters.risk("LOW"));
        assertEquals("Администратор", Formatters.role("ADMIN"));
        assertEquals("Редактирование", Formatters.role("SUPPORT"));
    }

    @Test
    public void unknownAndNullValuesAreHandled() {
        assertEquals("UNKNOWN", Formatters.status("UNKNOWN"));
        assertEquals("—", Formatters.status(null));
        assertEquals("—", Formatters.date(null));
        assertEquals("not-a-date", Formatters.date("not-a-date"));
    }

    @Test
    public void formatsIsoDateInGivenZone() {
        assertEquals("22.11.2026 17:30", Formatters.date("2026-11-22T14:30:00.123456Z", ZoneId.of("Europe/Moscow")));
    }

    @Test
    public void buildsFilterOptionsWithAnyChoice() {
        String[] values = Options.withAny(Options.STATUS);
        assertEquals("", values[0]);
        assertEquals("Любой", Options.statusLabels(values)[0]);
        assertEquals("Работает", Options.statusLabels(values)[1]);
        assertEquals(2, Options.indexOf(values, "STOPPED"));
    }
}
