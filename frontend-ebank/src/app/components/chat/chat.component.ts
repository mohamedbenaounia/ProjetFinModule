import { Component } from '@angular/core';
import { ChatService } from '../../services/chat.service';

interface Msg { role: 'user' | 'agent'; text: string; }

@Component({
  selector: 'app-chat',
  standalone: false,
  templateUrl: './chat.component.html'
})
export class ChatComponent {
  messages: Msg[] = [
    { role: 'agent', text: 'Bonjour ! Je suis l\'assistant E-Bank. Posez-moi une question sur les clients ou les comptes.' }
  ];
  input = '';
  loading = false;

  constructor(private chatService: ChatService) {}

  send(): void {
    const text = this.input.trim();
    if (!text || this.loading) return;
    this.messages.push({ role: 'user', text });
    this.input = '';
    this.loading = true;
    this.chatService.send(text).subscribe({
      next: res => { this.messages.push({ role: 'agent', text: res.answer }); this.loading = false; },
      error: () => { this.messages.push({ role: 'agent', text: 'Erreur: impossible de contacter l\'agent AI (vérifiez ai-agent sur le port 8087).'}); this.loading = false; }
    });
  }
}
