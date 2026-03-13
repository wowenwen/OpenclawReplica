package ai.openclaw.storage;

import ai.openclaw.config.OpenClawConfig;
import com.google.inject.Inject;
import org.rocksdb.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * RocksDB-based storage implementation.
 * 
 * Provides high-performance persistent storage using RocksDB.
 */
public class RocksDBStorageService implements StorageService {
    
    private static final Logger LOG = LoggerFactory.getLogger(RocksDBStorageService.class);
    
    static {
        // Load RocksDB native library
        RocksDB.loadLibrary();
    }
    
    private final OpenClawConfig config;
    private RocksDB db;
    private Options options;
    
    @Inject
    public RocksDBStorageService(OpenClawConfig config) {
        this.config = config;
    }
    
    @Override
    public void initialize() throws Exception {
        String storagePath = config.getStoragePath();
        
        // Create storage directory if needed
        File dir = new File(storagePath);
        if (!dir.exists()) {
            if (dir.mkdirs()) {
                LOG.info("Created storage directory: {}", storagePath);
            }
        }
        
        // Configure RocksDB options
        options = new Options()
            .setCreateIfMissing(true)
            .setCreateMissingColumnFamilies(true)
            .setCompressionType(CompressionType.LZ4_COMPRESSION)
            .setBottommostCompressionType(CompressionType.ZSTD_COMPRESSION)
            .setMaxOpenFiles(-1)
            .setKeepLogFileNum(5);
        
        // Add bloom filter for faster lookups
        BlockBasedTableConfig tableConfig = new BlockBasedTableConfig();
        tableConfig.setFilterPolicy(new BloomFilterPolicy(10, false));
        tableConfig.setBlockSize(4 * 1024);
        tableConfig.setBlockCache(new LRUCache(64 * 1024 * 1024));
        options.setTableFormatConfig(tableConfig);
        
        // Open the database
        try {
            db = RocksDB.open(options, storagePath);
            LOG.info("RocksDB storage initialized at: {}", storagePath);
        } catch (RocksDBException e) {
            LOG.error("Failed to open RocksDB at: {}", storagePath, e);
            throw new Exception("Failed to initialize storage: " + e.getMessage(), e);
        }
    }
    
    @Override
    public void put(String key, byte[] value) {
        try {
            db.put(key.getBytes(StandardCharsets.UTF_8), value);
            LOG.debug("Stored key: {}", key);
        } catch (RocksDBException e) {
            LOG.error("Failed to store key: {}", key, e);
            throw new RuntimeException("Storage error: " + e.getMessage(), e);
        }
    }
    
    @Override
    public byte[] get(String key) {
        try {
            return db.get(key.getBytes(StandardCharsets.UTF_8));
        } catch (RocksDBException e) {
            LOG.error("Failed to get key: {}", key, e);
            return null;
        }
    }
    
    @Override
    public void delete(String key) {
        try {
            db.delete(key.getBytes(StandardCharsets.UTF_8));
            LOG.debug("Deleted key: {}", key);
        } catch (RocksDBException e) {
            LOG.error("Failed to delete key: {}", key, e);
            throw new RuntimeException("Storage error: " + e.getMessage(), e);
        }
    }
    
    @Override
    public boolean exists(String key) {
        try {
            return db.get(key.getBytes(StandardCharsets.UTF_8)) != null;
        } catch (RocksDBException e) {
            LOG.error("Failed to check key existence: {}", key, e);
            return false;
        }
    }
    
    @Override
    public List<String> listKeys(String prefix) {
        List<String> keys = new ArrayList<>();
        byte[] prefixBytes = prefix.getBytes(StandardCharsets.UTF_8);
        
        try (RocksIterator iterator = db.newIterator()) {
            iterator.seek(prefixBytes);
            
            while (iterator.isValid()) {
                byte[] keyBytes = iterator.key();
                String key = new String(keyBytes, StandardCharsets.UTF_8);
                
                if (key.startsWith(prefix)) {
                    keys.add(key);
                    iterator.next();
                } else {
                    break;
                }
            }
        }
        
        return keys;
    }
    
    @Override
    public void close() {
        if (db != null) {
            db.close();
            LOG.info("RocksDB storage closed");
        }
        if (options != null) {
            options.close();
        }
    }
}
