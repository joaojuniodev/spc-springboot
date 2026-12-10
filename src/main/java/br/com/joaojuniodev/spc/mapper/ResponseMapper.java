package br.com.joaojuniodev.spc.mapper;

public interface ResponseMapper<E, D> {
    D toResponse(E entity);
}
