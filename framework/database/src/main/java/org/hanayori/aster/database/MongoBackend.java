package org.hanayori.aster.database;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Sorts;
import org.bson.Document;
import org.hanayori.aster.database.credential.StorageCredentials;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class MongoBackend implements Backend {

    private static final ReplaceOptions UPSERT = new ReplaceOptions().upsert(true);

    private final MongoClient client;
    private final MongoDatabase database;

    MongoBackend(StorageCredentials credentials) {
        this.client = MongoClients.create(credentials.getUri());
        this.database = this.client.getDatabase(credentials.getDatabase());
    }

    @Override
    public void prepare(String collection, Class<?> type) {
    }

    @Override
    public @Nullable Map<String, Object> find(String collection, String id) {
        Document document = this.collection(collection).find(Filters.eq("_id", id)).first();
        return document == null ? null : strip(document);
    }

    @Override
    public List<Map<String, Object>> findAll(String collection) {
        return this.collection(collection).find().map(MongoBackend::strip).into(new ArrayList<>());
    }

    @Override
    public List<Map<String, Object>> findBy(String collection, String path, Object value) {
        return this.collection(collection).find(Filters.eq(path, value)).map(MongoBackend::strip).into(new ArrayList<>());
    }

    @Override
    public List<Map<String, Object>> findTop(String collection, String path, int limit) {
        return this.collection(collection).find(Filters.type(path, "number")).sort(Sorts.descending(path)).limit(limit)
            .map(MongoBackend::strip).into(new ArrayList<>());
    }

    @Override
    public void save(String collection, String id, Map<String, Object> document) {
        Document stored = new Document(document);
        stored.put("_id", id);
        this.collection(collection).replaceOne(Filters.eq("_id", id), stored, UPSERT);
    }

    @Override
    public boolean delete(String collection, String id) {
        return this.collection(collection).deleteOne(Filters.eq("_id", id)).getDeletedCount() > 0;
    }

    @Override
    public long count(String collection) {
        return this.collection(collection).countDocuments();
    }

    @Override
    public void close() {
        this.client.close();
    }

    private MongoCollection<Document> collection(String name) {
        return this.database.getCollection(name);
    }

    private static Map<String, Object> strip(Document document) {
        document.remove("_id");
        return document;
    }
}
