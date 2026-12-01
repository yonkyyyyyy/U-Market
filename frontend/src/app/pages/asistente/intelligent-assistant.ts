import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Navbar } from '../../components/navbar/navbar';

type AssistantBotId = 'ventas' | 'marketing' | 'ideas';

interface AssistantBot {
  id: AssistantBotId;
  name: string;
  description: string;
  initials: string;
}

interface AssistantPrompt {
  botId: AssistantBotId;
  title: string;
  prompt: string;
}

@Component({
  selector: 'app-intelligent-assistant',
  imports: [FormsModule, Navbar],
  templateUrl: './intelligent-assistant.html'
})
export class IntelligentAssistant {
  readonly bots: AssistantBot[] = [
    {
      id: 'ventas',
      name: 'Asesor de ventas',
      description: 'Mejora tus publicaciones y conecta con compradores.',
      initials: 'AV'
    },
    {
      id: 'marketing',
      name: 'Marketing',
      description: 'Encuentra ideas para promocionar tus productos.',
      initials: 'MK'
    },
    {
      id: 'ideas',
      name: 'Ideas de negocio',
      description: 'Explora oportunidades para crecer en U-Market.',
      initials: 'IN'
    }
  ];

  readonly prompts: AssistantPrompt[] = [
    {
      botId: 'ventas',
      title: 'Mejora mi publicación',
      prompt: 'Ayúdame a redactar una publicación atractiva para vender mi producto.'
    },
    {
      botId: 'ventas',
      title: 'Sugerir un precio',
      prompt: '¿Qué información debería considerar para definir el precio de mi producto?'
    },
    {
      botId: 'marketing',
      title: 'Crear una promoción',
      prompt: 'Dame ideas para promocionar mi producto entre estudiantes universitarios.'
    },
    {
      botId: 'marketing',
      title: 'Escribir un anuncio',
      prompt: 'Ayúdame a preparar un anuncio breve y claro para mi publicación.'
    },
    {
      botId: 'ideas',
      title: 'Explorar una oportunidad',
      prompt: '¿Cómo puedo validar una idea de negocio dentro de mi comunidad universitaria?'
    },
    {
      botId: 'ideas',
      title: 'Conocer a mis clientes',
      prompt: 'Sugiere preguntas para conocer mejor las necesidades de mis posibles clientes.'
    }
  ];

  selectedBot = this.bots[0];
  draft = '';
  statusMessage = '';

  get visiblePrompts(): AssistantPrompt[] {
    return this.prompts.filter(prompt => prompt.botId === this.selectedBot.id);
  }

  selectBot(bot: AssistantBot): void {
    this.selectedBot = bot;
    this.statusMessage = '';
  }

  usePrompt(prompt: string): void {
    this.draft = prompt;
    this.statusMessage = '';
  }

  sendMessage(): void {
    if (!this.draft.trim()) {
      return;
    }

    this.statusMessage = 'El chat todavía no está conectado a un servicio de IA. Tu mensaje no se envió.';
  }
}
