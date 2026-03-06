package com.malinghan.marketpulse.cache.mapper;

import com.malinghan.marketpulse.model.Symbol;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;

@Mapper
public interface SymbolMapper {
    List<Symbol> findAll();
}
