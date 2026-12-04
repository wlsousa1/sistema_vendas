package com.willian.sistema_vendas.services;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.willian.sistema_vendas.entities.Usuario;
import com.willian.sistema_vendas.repositories.UsuarioRepository;

/**
 * Faz a ponte entre o Spring Security e a tabela de usuários:
 * no login HTTP Basic, o "username" é o e-mail e a senha é comparada com o hash BCrypt do banco.
 */
@Service
public class UsuarioDetailsService implements UserDetailsService {

	private final UsuarioRepository repository;

	public UsuarioDetailsService(UsuarioRepository repository) {
		this.repository = repository;
	}

	@Override
	@Transactional(readOnly = true)
	public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
		Usuario usuario = repository.findByEmailIgnoreCase(email.trim())
				.orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado: " + email));

		return User.withUsername(usuario.getEmail())
				.password(usuario.getSenha())
				.roles(usuario.getPerfil().name()) // vira ROLE_ADMIN ou ROLE_VENDEDOR
				.disabled(!usuario.getAtivo()) // usuário desativado não consegue entrar
				.build();
	}
}
