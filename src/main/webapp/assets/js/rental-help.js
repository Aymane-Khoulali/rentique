(() => {
    'use strict';
    const root = document.currentScript.dataset.root;
    const host = document.createElement('rentique-help');
    const panel = host.attachShadow({mode: 'open'});
    panel.innerHTML = `
      <button id="launch" aria-expanded="false" aria-controls="chat">
        <svg width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" aria-hidden="true">
          <path d="M7 18H3l2-4a9 9 0 1 1 3 4Z"/><path d="M9 10h8m-8 4h5"/>
        </svg> Ask Rentique
      </button>
      <section hidden id="chat" aria-label="Rentique rental help">
        <header><strong>Rentique<span>.</span></strong>
          <button id="lang" aria-label="Français">FR</button>
          <button id="close" aria-label="Close">×</button>
        </header>
        <div id="log" role="log" aria-live="polite"></div>
        <div id="topics"></div>
        <form><input maxlength="240" autocomplete="off" required>
          <button type="submit">↑</button>
        </form>
      </section>`;
    const $ = selector => panel.querySelector(selector);
    const css = document.createElement('link');
    css.rel = 'stylesheet';
    css.href = root + '/assets/css/rental-help.css';
    css.onload = () => document.body.append(host);
    panel.prepend(css);

    let french = false;
    const t = (en, fr) => french ? fr : en;
    const fleet = '/vehicles';
    const bookings = '/customer/reservations';
    const invoices = '/customer/invoices';
    const normalize = s => s.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '')
        .replace(/[^a-z0-9]+/g, ' ').trim();

    const bookingPattern = /\b(book\w*|reserv\w*|rent|louer)\b/;
    const topics = [
        [/\b(cancel\w*|modify|reschedule|change|annul\w*|modifi\w*)\b/,
            'Check your reservation and contact the agency to request a change or cancellation. I cannot change bookings.',
            'Consultez votre réservation et contactez l’agence pour la modifier ou l’annuler. Je ne peux pas modifier une réservation.', bookings],
        [/\b(invoice\w*|receipt\w*|facture\w*)\b/,
            'An invoice is issued when staff record the return. Sign in with the customer account used for the booking to see the breakdown.',
            'La facture est émise au retour enregistré par l’agence. Connectez-vous avec le compte utilisé pour réserver.', invoices],
        [/\b(pending|confirmed|status|attente|statut|confirm\w*)\b/,
            'Pending means the agency is reviewing your request. Only a confirmed booking secures the vehicle. Check your current status in My Reservations.',
            'En attente signifie que l’agence examine la demande. Seule la confirmation garantit la réservation. Consultez votre statut dans vos réservations.', bookings],
        [/\b(available|availability|free cars|dispo\w*|dates?)\b/,
            'Enter both pickup and return times in the fleet filters. The return must be later than pickup. Availability is checked again at confirmation.',
            'Indiquez les dates et heures de départ et de retour dans les filtres du parc. Le retour doit suivre le départ. La disponibilité est revérifiée à la confirmation.', fleet],
        [/\b(gps|equipment|extras?|accessories|equipement\w*|options?)\b/,
            'Open a vehicle to see available extras and their daily rates. Choose equipment before submitting your request.',
            'Ouvrez la fiche du véhicule pour voir les équipements et leurs tarifs par jour. Choisissez vos options avant de réserver.', fleet],
        [/\b(pickup|pick up|collect|return|retour\w*|recuper\w*)\b/,
            'For a confirmed booking, pickup starts at the scheduled time and must be before the planned return. Staff record mileage and fuel at pickup and return.',
            'Après confirmation, le retrait est possible à partir de l’heure prévue et avant le retour prévu. L’agent relève le kilométrage et le carburant au départ et au retour.', bookings],
        [/\b(register|sign up|create an account|inscri\w*|creer un compte)\b/,
            'Register with your email, then sign in to submit a booking. Never share passwords here.',
            'Inscrivez-vous avec votre adresse e-mail puis connectez-vous pour réserver. Ne partagez jamais votre mot de passe ici.', '/register'],
        [/\b(login|log in|sign in|connexion|connecter)\b/,
            'Use the email and password you registered with on the sign-in page. Never enter your password here.',
            'Utilisez vos identifiants sur la page de connexion. Ne saisissez jamais votre mot de passe ici.', '/login'],
        [bookingPattern,
            'Sign in, choose a car in Our Fleet, set pickup and return times, then submit your request. It stays pending until an agent confirms it.',
            'Connectez-vous, choisissez un véhicule et les horaires de départ et de retour, puis envoyez la demande. Elle reste en attente de confirmation par un agent.', fleet]
    ];

    async function facts(topic) {
        const res = await fetch(root + '/rental-help?topic=' + topic, {
            credentials: 'omit', signal: AbortSignal.timeout(6000)
        });
        if (!res.ok) throw new Error('Unavailable');
        return (await res.text()).trim().split('\n').map(line => line.trim().split('\t'));
    }

    let lastCar;
    async function answer(question) {
        const q = normalize(question);
        if (/\b(hi|hello|hey|bonjour|salut)\b$/.test(q) && q.split(' ').length === 1)
            return [t('Hi! What would you like to know about renting a car?', 'Bonjour ! Comment puis-je vous aider ?')];
        const unknown = [t('I can’t verify that here. Please check with the agency. I can help with bookings, prices, returns and invoices.',
            'Je ne peux pas vérifier ce point. Contactez l’agence. Je peux expliquer les réservations, tarifs, retours et factures.')];
        if (/\b(insurance|assurance|deposit|caution|refund\w*|age|license|licence|permis|payment|paiement|accident|damage|documents?)\b/.test(q)) return unknown;
        if (/\b(late|overdue|penalty|retard|penalite\w*|vat|tax\w*|tva)\b/.test(q)) {
            const [[vat, fee]] = await facts('billing');
            if (!fee || !Number.isFinite(+fee) || !Number.isFinite(+vat)) throw new Error('No rates');
            return [t(`Each started 24-hour period after the planned return costs ${fee} MAD, even for one hour. Current VAT is ${vat}% and also applies to late fees.`,
                `Chaque tranche de 24 h entamée après le retour prévu coûte ${fee} MAD, même pour une heure. La TVA actuelle de ${vat} % s’applique aussi aux pénalités.`)];
        }
        const duration = q.match(/(?:^| )(\d{1,3}) (?:days?|jours?)\b/);
        const priceQuestion = /\b(price\w*|cost|how much|prix|combien|tarifs?|rates?)\b/.test(q);
        for (const [pattern, en, fr, link] of topics) {
            if (pattern.test(q) && !(pattern === bookingPattern && priceQuestion))
                return [t(en, fr), link];
        }
        if (!q || q.length < 3) return unknown;
        const cars = (await facts('fleet')).filter(([name, rate, id]) =>
            name && /^\d+(\.\d+)?$/.test(rate) && /^\d+$/.test(id));
        const followUp = lastCar && /^(and |et |what about |how much )?(for |pour )?([0-9]+ (days?|jours?)|how much|combien|its price)$/.test(q);
        const tokens = (followUp ? normalize(lastCar) : q).split(' ');
        const score = ([name]) => normalize(name).split(' ').filter(w => w.length >= 2 && tokens.includes(w)).length;
        const best = cars.reduce((n, car) => Math.max(n, score(car)), 0);
        if (!best && !/\b(price\w*|rates?|cost|cheapest|budget|prix|tarifs?|moins cher|how much|combien|fleet|cars|voitures)\b/.test(q)) return unknown;
        const matches = cars.filter(car => score(car) === best).sort((a,b) => +a[1] - +b[1]);
        if (!matches.length) return [t('No catalogue rates available.', 'Aucun tarif disponible.'), fleet];
        const [name, rate, id] = matches[0];
        lastCar = name;
        if (duration && +duration[1] > 0 && (best || priceQuestion)) {
            const days = Number(duration[1]);
            const total = (Math.round(Number(rate) * 100) * days / 100).toFixed(2);
            return [t(`Example: ${name} · ${days} × ${rate} = ${total} MAD before VAT and extras. Check availability before booking.`,
                `Exemple : ${name} · ${days} × ${rate} = ${total} MAD hors TVA et options. Vérifiez la disponibilité avant de réserver.`),
                '/vehicle?id=' + id];
        }
        const prefix = best ? '' : t('Lowest catalogue rate · ', 'Tarif minimum du parc · ');
        return [prefix + t(`${name} from ${rate} MAD/day before extras and VAT. Check your dates in Our Fleet.`,
            `${name} dès ${rate} MAD/jour hors options et TVA. Vérifiez les dates dans le parc.`), best ? '/vehicle?id=' + id : fleet];
    }

    function message(text, link, mine = false) {
        const p = document.createElement('p');
        p.textContent = text;
        if (mine) p.className = 'mine';
        if (link) {
            const a = document.createElement('a');
            a.href = root + link;
            a.textContent = ({
                [fleet]: t('Our Fleet', 'Voir le parc'), [bookings]: t('My Reservations', 'Mes réservations'),
                [invoices]: t('My Invoices', 'Mes factures'), '/register': t('Register', 'Inscription'),
                '/login': t('Sign in', 'Connexion')
            })[link] || t('View vehicle', 'Voir le véhicule');
            p.append(a);
        }
        const log = $('#log');
        log.append(p);
        if (log.children.length > 40) log.firstChild.remove();
        log.scrollTop = log.scrollHeight;
        return p;
    }

    const input = $('input');
    async function ask(text) {
        if (!text.trim() || input.disabled) return;
        message(text, null, true);
        input.value = '';
        input.disabled = true;
        const pending = message('…');
        try {
            const result = await answer(text);
            pending.remove();
            message(...result);
        } catch {
            pending.remove();
            message(t('Live rates are unavailable. Please try again later.', 'Tarifs indisponibles. Réessayez plus tard.'), fleet);
        } finally {
            input.disabled = false;
            if (!$('#chat').hidden) input.focus();
        }
    }

    function language() {
        $('#chat').lang = t('en','fr');
        $('#lang').textContent = t('FR','EN');
        $('#lang').ariaLabel = t('Français','English');
        $('#close').ariaLabel = t('Close','Fermer');
        input.placeholder = input.ariaLabel = t('Ask a rental question…','Votre question…');
        $('button[type=submit]').ariaLabel = t('Send','Envoyer');
        $('#topics').replaceChildren();
        for (const label of t(['How to book','Daily rates','Late return','Invoices'],
                              ['Réserver','Tarifs','Retard','Factures'])) {
            const button = document.createElement('button');
            button.textContent = label;
            button.onclick = () => ask(label);
            $('#topics').append(button);
        }
        message(t('Welcome! I’m Rentique’s automated rental guide. Ask about a model, booking or invoice. Keep personal details private.',
                  'Bonjour ! Je suis le guide automatique Rentique. Posez une question sur un modèle, une réservation ou une facture. Évitez les données personnelles.'));
    }

    function toggle(open) {
        $('#chat').hidden = !open;
        $('#launch').hidden = open;
        $('#launch').setAttribute('aria-expanded', String(open));
        (open ? input : $('#launch')).focus();
    }
    $('#launch').onclick = () => toggle(true);
    $('#close').onclick = () => toggle(false);
    panel.addEventListener('keydown', e => { if (e.key === 'Escape') toggle(false); });
    $('#lang').onclick = () => { french = !french; language(); };
    $('form').onsubmit = e => { e.preventDefault(); ask(input.value); };
    language();
})();
