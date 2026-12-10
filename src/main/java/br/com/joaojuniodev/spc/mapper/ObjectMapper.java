package br.com.joaojuniodev.spc.mapper;

public interface ObjectMapper<E, D, R> extends ResponseMapper<E, D> {
    E toEntity(R request);
}
