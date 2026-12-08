package mk.ukim.finki.wp.labbwp.service;

import mk.ukim.finki.wp.labbwp.model.Player;

import java.util.List;

public interface PlayerService {
    List<Player> listPlayers();
    Player findByPlayerId(Long playerId);
}