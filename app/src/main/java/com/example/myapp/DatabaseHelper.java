package com.example.myapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {
    
    private static final String DATABASE_NAME = "ImageBeautifier.db";
    private static final int DATABASE_VERSION = 1;
    
    // Table name
    private static final String TABLE_SETTINGS = "settings";
    
    // Column names
    private static final String KEY_ID = "id";
    private static final String KEY_API_KEY = "api_key";
    
    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }
    
    @Override
    public void onCreate(SQLiteDatabase db) {
        String CREATE_SETTINGS_TABLE = "CREATE TABLE " + TABLE_SETTINGS + "("
                + KEY_ID + " INTEGER PRIMARY KEY,"
                + KEY_API_KEY + " TEXT" + ")";
        db.execSQL(CREATE_SETTINGS_TABLE);
    }
    
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_SETTINGS);
        onCreate(db);
    }
    
    // Save API Key
    public void saveApiKey(String apiKey) {
        SQLiteDatabase db = this.getWritableDatabase();
        
        ContentValues values = new ContentValues();
        values.put(KEY_API_KEY, apiKey);
        
        // Check if key exists
        Cursor cursor = db.query(TABLE_SETTINGS, new String[]{KEY_ID}, 
                KEY_ID + "=?", new String[]{"1"}, null, null, null);
        
        if (cursor != null && cursor.getCount() > 0) {
            // Update existing
            db.update(TABLE_SETTINGS, values, KEY_ID + "=?", new String[]{"1"});
        } else {
            // Insert new
            values.put(KEY_ID, 1);
            db.insert(TABLE_SETTINGS, null, values);
        }
        
        if (cursor != null) {
            cursor.close();
        }
        db.close();
    }
    
    // Get API Key
    public String getApiKey() {
        SQLiteDatabase db = this.getReadableDatabase();
        String apiKey = "";
        
        Cursor cursor = db.query(TABLE_SETTINGS, new String[]{KEY_API_KEY},
                KEY_ID + "=?", new String[]{"1"}, null, null, null);
        
        if (cursor != null && cursor.moveToFirst()) {
            int columnIndex = cursor.getColumnIndex(KEY_API_KEY);
            if (columnIndex >= 0) {
                apiKey = cursor.getString(columnIndex);
            }
            cursor.close();
        }
        
        db.close();
        return apiKey;
    }
}
