package com.aicompanion.app.data.local;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class CompanionDao_Impl implements CompanionDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<CompanionEntity> __insertionAdapterOfCompanionEntity;

  private final EntityDeletionOrUpdateAdapter<CompanionEntity> __deletionAdapterOfCompanionEntity;

  private final SharedSQLiteStatement __preparedStmtOfDeleteById;

  public CompanionDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfCompanionEntity = new EntityInsertionAdapter<CompanionEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `companions` (`id`,`name`,`avatarType`,`avatarEmoji`,`avatarImage`,`systemPrompt`,`temperature`) VALUES (?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final CompanionEntity entity) {
        statement.bindString(1, entity.getId());
        statement.bindString(2, entity.getName());
        statement.bindString(3, entity.getAvatarType());
        statement.bindString(4, entity.getAvatarEmoji());
        statement.bindString(5, entity.getAvatarImage());
        statement.bindString(6, entity.getSystemPrompt());
        statement.bindDouble(7, entity.getTemperature());
      }
    };
    this.__deletionAdapterOfCompanionEntity = new EntityDeletionOrUpdateAdapter<CompanionEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `companions` WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final CompanionEntity entity) {
        statement.bindString(1, entity.getId());
      }
    };
    this.__preparedStmtOfDeleteById = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM companions WHERE id = ?";
        return _query;
      }
    };
  }

  @Override
  public Object upsert(final CompanionEntity c, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfCompanionEntity.insert(c);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object delete(final CompanionEntity c, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __deletionAdapterOfCompanionEntity.handle(c);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteById(final String id, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteById.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeleteById.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<CompanionEntity>> observeAll() {
    final String _sql = "SELECT * FROM companions ORDER BY name ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"companions"}, new Callable<List<CompanionEntity>>() {
      @Override
      @NonNull
      public List<CompanionEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfAvatarType = CursorUtil.getColumnIndexOrThrow(_cursor, "avatarType");
          final int _cursorIndexOfAvatarEmoji = CursorUtil.getColumnIndexOrThrow(_cursor, "avatarEmoji");
          final int _cursorIndexOfAvatarImage = CursorUtil.getColumnIndexOrThrow(_cursor, "avatarImage");
          final int _cursorIndexOfSystemPrompt = CursorUtil.getColumnIndexOrThrow(_cursor, "systemPrompt");
          final int _cursorIndexOfTemperature = CursorUtil.getColumnIndexOrThrow(_cursor, "temperature");
          final List<CompanionEntity> _result = new ArrayList<CompanionEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final CompanionEntity _item;
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpAvatarType;
            _tmpAvatarType = _cursor.getString(_cursorIndexOfAvatarType);
            final String _tmpAvatarEmoji;
            _tmpAvatarEmoji = _cursor.getString(_cursorIndexOfAvatarEmoji);
            final String _tmpAvatarImage;
            _tmpAvatarImage = _cursor.getString(_cursorIndexOfAvatarImage);
            final String _tmpSystemPrompt;
            _tmpSystemPrompt = _cursor.getString(_cursorIndexOfSystemPrompt);
            final float _tmpTemperature;
            _tmpTemperature = _cursor.getFloat(_cursorIndexOfTemperature);
            _item = new CompanionEntity(_tmpId,_tmpName,_tmpAvatarType,_tmpAvatarEmoji,_tmpAvatarImage,_tmpSystemPrompt,_tmpTemperature);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getById(final String id, final Continuation<? super CompanionEntity> $completion) {
    final String _sql = "SELECT * FROM companions WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<CompanionEntity>() {
      @Override
      @Nullable
      public CompanionEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfAvatarType = CursorUtil.getColumnIndexOrThrow(_cursor, "avatarType");
          final int _cursorIndexOfAvatarEmoji = CursorUtil.getColumnIndexOrThrow(_cursor, "avatarEmoji");
          final int _cursorIndexOfAvatarImage = CursorUtil.getColumnIndexOrThrow(_cursor, "avatarImage");
          final int _cursorIndexOfSystemPrompt = CursorUtil.getColumnIndexOrThrow(_cursor, "systemPrompt");
          final int _cursorIndexOfTemperature = CursorUtil.getColumnIndexOrThrow(_cursor, "temperature");
          final CompanionEntity _result;
          if (_cursor.moveToFirst()) {
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpAvatarType;
            _tmpAvatarType = _cursor.getString(_cursorIndexOfAvatarType);
            final String _tmpAvatarEmoji;
            _tmpAvatarEmoji = _cursor.getString(_cursorIndexOfAvatarEmoji);
            final String _tmpAvatarImage;
            _tmpAvatarImage = _cursor.getString(_cursorIndexOfAvatarImage);
            final String _tmpSystemPrompt;
            _tmpSystemPrompt = _cursor.getString(_cursorIndexOfSystemPrompt);
            final float _tmpTemperature;
            _tmpTemperature = _cursor.getFloat(_cursorIndexOfTemperature);
            _result = new CompanionEntity(_tmpId,_tmpName,_tmpAvatarType,_tmpAvatarEmoji,_tmpAvatarImage,_tmpSystemPrompt,_tmpTemperature);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
