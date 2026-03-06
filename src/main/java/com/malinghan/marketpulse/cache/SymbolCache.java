package com.malinghan.marketpulse.cache;

import com.malinghan.marketpulse.cache.mapper.SymbolMapper;
import com.malinghan.marketpulse.model.Symbol;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class SymbolCache {

    private final SymbolMapper symbolMapper;

    private final ConcurrentHashMap<Long, Symbol> byId = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Symbol> bySymbol = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        refresh();
    }

    @Scheduled(fixedDelay = 60000)
    public void refresh() {
        try {
            List<Symbol> symbols = symbolMapper.findAll();
            ConcurrentHashMap<Long, Symbol> newById = new ConcurrentHashMap<>();
            ConcurrentHashMap<String, Symbol> newBySymbol = new ConcurrentHashMap<>();
            for (Symbol s : symbols) {
                newById.put(s.getId(), s);
                newBySymbol.put(s.getSymbol().toUpperCase(), s);
            }
            byId.clear();
            byId.putAll(newById);
            bySymbol.clear();
            bySymbol.putAll(newBySymbol);
            log.info("SymbolCache refreshed: {} symbols", symbols.size());
        } catch (Exception e) {
            log.error("SymbolCache refresh failed", e);
        }
    }

    public Symbol getById(Long id) {
        return byId.get(id);
    }

    public Symbol getBySymbol(String symbol) {
        if (symbol == null) return null;
        return bySymbol.get(symbol.toUpperCase());
    }
}
