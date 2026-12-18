package org.inaturalist.android;

import android.database.Cursor;
import android.database.sqlite.SQLiteCursor;
import android.database.sqlite.SQLiteCursorDriver;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQuery;
import android.util.Pair;

import org.tinylog.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;

public class TrackingCursor extends SQLiteCursor {
    private static List<TrackingCursor> openCursors = Collections.synchronizedList(new LinkedList<>());
    private String[] mSelectionArgs;
    public String query;
    public Date dateAdded;

    public TrackingCursor(SQLiteDatabase db, SQLiteCursorDriver driver,
                          String editTable, SQLiteQuery query) {
        super(db, driver, editTable, query);
        this.query = query.toString();
        this.dateAdded = new Date();
        List<TrackingCursor> cursorsToClose = null;
        synchronized (openCursors) {
            if (openCursors.size() >= 100) {
                Logger.tag("TrackingCursor").debug("Open cursors: " + (openCursors.size() + 1));

                Collections.sort(openCursors, new Comparator<TrackingCursor>() {
                    @Override
                    public int compare(TrackingCursor t1, TrackingCursor t2) {
                        return t1.dateAdded.compareTo(t2.dateAdded);
                    }
                });

                int countToClose = Math.min(openCursors.size(), Math.max(20, openCursors.size() - 99));
                List<TrackingCursor> oldest = openCursors.subList(0, countToClose);
                cursorsToClose = new ArrayList<>(oldest);
                oldest.clear();
            }

            openCursors.add(this);
        }

        if (cursorsToClose != null) {
            for (TrackingCursor cursor : cursorsToClose) {
                Logger.tag("TrackingCursor").debug("Closing Open Cursor: " + cursor.dateAdded + ": " + cursor.query);
                try {
                    cursor.close();
                } catch (Exception e) {
                    Logger.tag("TrackingCursor").error(e);
                }
            }
        }
    }

    @Override
    public void close() {
        try {
            if (!isClosed()) {
                super.close();
            }
        } finally {
            synchronized (openCursors) {
                openCursors.remove(this);
            }
        }
    }

    public void setSelectionArgs(String[] selectionArgs) {
        mSelectionArgs = selectionArgs;
    }

}