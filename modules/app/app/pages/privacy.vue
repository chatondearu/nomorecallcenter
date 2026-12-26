<script setup lang="ts">
import { repoUrl } from '../utils/links'

// Public policy, also the Google Play privacy policy URL: plain static text, readable without sign-in.
// Keep it in step with `components/site/Privacy.vue` and with what the code collects.
useHead({
  title: 'Politique de confidentialité / Privacy policy · NoMoreCallCenter',
})

const contact = 'contact@neomatix.ltd'
const dpcUrl = 'https://www.dataprotection.ie'
const h2 = 'text-headline-md'
const h3 = 'text-title-md mt-md'
</script>

<template>
  <div class="site min-h-dvh bg-system-background text-system-on-background">
    <header class="mx-auto max-w-3xl w-full flex flex-wrap items-center justify-between gap-sm px-md py-md">
      <a href="/" class="flex" translate="no">
        <BrandLogo />
      </a>
      <nav class="flex gap-md" aria-label="Langue / Language">
        <a class="site-link" href="#fr" lang="fr">Français</a>
        <a class="site-link" href="#en" lang="en">English</a>
      </nav>
    </header>

    <main class="mx-auto max-w-3xl w-full flex flex-col gap-xl px-md py-lg [&_ul]:list-disc [&_ul]:pl-lg">
      <h1 class="text-headline-lg">
        <span lang="fr">Politique de confidentialité</span> / <span lang="en">Privacy policy</span>
      </h1>

      <article id="fr" lang="fr" class="flex flex-col gap-sm scroll-mt-lg">
        <h2 :class="h2">
          Politique de confidentialité de NoMoreCallCenter
        </h2>
        <p>Dernière mise à jour&nbsp;: 26 décembre 2026. Application Android NoMoreCallCenter (paquet <code>net.neomatix.nmcc</code>) et son serveur, l’«&nbsp;instance&nbsp;».</p>

        <h3 :class="h3">
          Éditeur, responsable du traitement et contact
        </h3>
        <p>
          Éditeur de l’application&nbsp;: Neo Matix Limited, société immatriculée en Irlande sous le numéro 653828,
          Pod 2, The Old Station House, 15A Main Street, Blackrock, Co. Dublin, Irlande.
          Neo Matix ne reçoit aucune donnée de l’application et ne propose au public aucun compte NoMoreCallCenter.
        </p>
        <p>
          <strong>Sans serveur connecté, l’application n’envoie rien.</strong> Un compte n’existe que si vous la connectez à un serveur hébergé par vous ou par quelqu’un d’autre&nbsp;:
          l’exploitant de ce serveur est le responsable du traitement de vos données. C’est à lui (en général la personne qui vous a invité) qu’il faut adresser vos demandes.
        </p>
        <p>
          Pour les questions sur l’application ou cette page&nbsp;: <a class="site-link" :href="`mailto:${contact}`">{{ contact }}</a>.
          Si vous nous écrivez, Neo Matix traite votre adresse et votre message pour vous répondre (intérêt légitime).
        </p>

        <h3 :class="h3">
          Visiteurs du site nmcc.neomatix.ltd
        </h3>
        <p>
          Le site nmcc.neomatix.ltd est hébergé sur un serveur exploité par Neo Matix. Quand vous le visitez, ce serveur enregistre des journaux techniques de requêtes, tels que votre adresse IP, la date et l’adresse (URL) demandée.
          Neo Matix est responsable de ce traitement, fondé sur son intérêt légitime à la sécurité du site (article 6(1)(f)), et ne conserve ces journaux que le temps nécessaire à la sécurité.
          Consulter cette page ne dépose aucun cookie. Les droits décrits plus bas s’exercent pour ces journaux auprès de <a class="site-link" :href="`mailto:${contact}`">{{ contact }}</a>.
        </p>

        <h3 :class="h3">
          Ce qui reste sur votre téléphone
        </h3>
        <ul>
          <li>Un journal des 100 derniers appels analysés (numéro, règle appliquée, heure, résultat) et le dernier appel analysé.</li>
          <li>Vos règles, les listes de blocage, vos réglages, l’adresse de l’instance, votre e-mail et le cookie de session.</li>
          <li>Une file d’au plus 200 appels et SMS bloqués en attente d’envoi. La déconnexion vide cette file. <strong>Après la version 0.4.0, elle n’est remplie que si vous êtes connecté à une instance et avez accepté l’envoi&nbsp;; jusqu’à la 0.4.0, les appels analysés avant la connexion y sont aussi gardés, puis envoyés à la connexion.</strong></li>
          <li>La sauvegarde Android, si vous l’avez activée, peut copier les règles, listes, réglages, adresse de l’instance et e-mail. Elle ne copie ni le journal, ni la file d’envoi, ni le cookie de session.</li>
        </ul>

        <h3 :class="h3">
          Autorisations Android
        </h3>
        <ul>
          <li>Filtrage d’appels&nbsp;: l’application reçoit le numéro des appels entrants pour les autoriser ou les bloquer. Les appels que vous passez ne sont ni enregistrés ni envoyés.</li>
          <li>Contacts (facultatif)&nbsp;: si vous accordez l’accès, le numéro appelant, ou celui que vous testez, est comparé à vos contacts sur le téléphone, quel que soit le réglage. Vos contacts passent toujours, sauf ceux que vous bloquez vous-même. Le carnet de contacts n’est jamais envoyé. Les appels de vos contacts sont alors analysés, et leurs numéros envoyés comme les autres. <strong>Jusqu’à la version 0.5.1, la comparaison n’a lieu qu’avec le réglage «&nbsp;Contacts uniquement&nbsp;».</strong></li>
          <li>SMS (facultatif, réception et lecture&nbsp;; APK GitHub uniquement, la version Google Play n’a aucune autorisation SMS)&nbsp;: pour chaque SMS reçu, l’application lit le numéro de l’expéditeur pour le filtrer. Elle n’enregistre ni n’envoie le contenu des messages et ne lit pas les messages déjà stockés. Seul l’expéditeur d’un SMS bloqué est transmis à l’instance. Si vous avez aussi accordé l’accès aux contacts, ce numéro est comparé à vos contacts sur le téléphone&nbsp;: les SMS de vos contacts passent, sauf ceux des numéros que vous bloquez vous-même. <strong>Jusqu’à la version 0.5.1, le filtre SMS ne consulte pas vos contacts.</strong></li>
          <li>Notifications (facultatif, pour signaler un appel bloqué) et accès à Internet (pour joindre votre instance).</li>
        </ul>

        <h3 :class="h3">
          Ce que votre serveur enregistre
        </h3>
        <ul>
          <li>Compte&nbsp;: nom, adresse e-mail, mot de passe (stocké haché), rôle, dates de création et de modification, et date d’une demande de suppression.</li>
          <li>Sessions&nbsp;: jeton, adresse IP, navigateur ou application (user-agent), dates.</li>
          <li>Invitations&nbsp;: e-mail de la personne invitée s’il est renseigné, jeton, expiration, auteur et compte créé.</li>
          <li>Appels entrants analysés (autorisés ou bloqués) et SMS bloqués&nbsp;: numéro complet, ses huit premiers chiffres, une empreinte à clé, le résultat, l’heure et le compte.</li>
          <li>Règles personnelles&nbsp;: numéro ou préfixe, autorisation ou blocage, durée et expiration.</li>
          <li>Propositions à la liste partagée&nbsp;: numéro ou préfixe, auteur, décision et personne qui a décidé.</li>
          <li>Révélations de numéro par un administrateur&nbsp;: administrateur, membre, événement, début du numéro et heure.</li>
          <li>L’hébergement (serveur web, proxy) peut tenir des journaux techniques (adresse IP, heure, adresse demandée).</li>
        </ul>
        <p>Les numéros peuvent être ceux d’autres personnes (appelants, expéditeurs). Elles disposent des mêmes droits, décrits plus bas.</p>

        <h3 :class="h3">
          Finalités et bases légales (RGPD, article 6)
        </h3>
        <p>L’exploitant de votre serveur, responsable du traitement, détermine ces bases. Pour les usages prévus par le logiciel&nbsp;:</p>
        <ul>
          <li>Compte, invitations, synchronisation des règles et des listes, historique et statistiques&nbsp;: exécution du service que vous demandez (article 6(1)(b)).</li>
          <li>Traitement des numéros d’appelants et d’expéditeurs (blocage du démarchage, statistiques, modération de la liste partagée)&nbsp;: intérêt légitime à se protéger des appels et messages non désirés (article 6(1)(f)).</li>
          <li>Sécurité, sessions, journaux techniques et trace des révélations&nbsp;: intérêt légitime à protéger le service et les données (article 6(1)(f)).</li>
        </ul>

        <h3 :class="h3">
          Qui voit quoi
        </h3>
        <ul>
          <li>Vous&nbsp;: vos appels, vos règles et vos statistiques.</li>
          <li>L’administrateur de l’instance&nbsp;: les comptes (e-mail, rôle), les invitations, les propositions, et pour chaque appel le compte, l’heure, le résultat, les huit premiers chiffres et une empreinte. Il peut révéler un numéro, un à la fois, et chaque révélation est consignée. Les propositions à la liste partagée lui sont affichées en entier, sans que cette consultation soit consignée. En envoyant des numéros d’essai et en comparant les empreintes, il pourrait aussi en retrouver sans trace.</li>
          <li>La personne qui gère le serveur&nbsp;: toute la base, où les numéros sont en clair.</li>
          <li>Les autres membres&nbsp;: des totaux, les débuts de numéro les plus fréquents et, pour les 50 derniers appels de l’instance, le début du numéro, l’heure et le résultat, sans le compte concerné. Ce n’est pas un anonymat. Une proposition acceptée ajoute son numéro ou préfixe, en entier, à la liste partagée que reçoivent tous les membres.</li>
        </ul>

        <h3 :class="h3">
          Hébergement et partage
        </h3>
        <p>
          L’application n’échange qu’avec le serveur dont vous saisissez l’adresse. Le logiciel ne contient ni publicité ni outil de mesure d’audience, et ne vend pas de données.
          L’hébergement, ses prestataires, les sauvegardes et d’éventuels transferts hors de l’Espace économique européen dépendent de l’exploitant de votre serveur&nbsp;: interrogez-le.
          Les liens vers d’autres sites (GitHub, ARCEP) sont soumis à leurs propres politiques.
        </p>

        <h3 :class="h3">
          Cookies
        </h3>
        <p>Un seul type de cookie, strictement nécessaire&nbsp;: le cookie de session, déposé à la connexion. Ni cookie publicitaire ni cookie de mesure d’audience.</p>

        <h3 :class="h3">
          Sécurité
        </h3>
        <p>
          Mots de passe hachés, accès protégé par compte, comptes sur invitation, droits d’administration séparés, révélations consignées.
          Les numéros sont stockés en clair dans la base. La version Google Play n’accepte qu’une instance en HTTPS. L’APK GitHub accepte aussi le HTTP non chiffré&nbsp;: même alors, n’utilisez qu’une adresse en HTTPS hors de votre réseau local.
        </p>

        <h3 :class="h3">
          Durées de conservation
        </h3>
        <ul>
          <li>Appels et SMS enregistrés&nbsp;: 90 jours par défaut (réglable sur chaque instance). La suppression est faite à la première activité sur l’instance après ce délai.</li>
          <li>Traces des révélations&nbsp;: 12 mois, supprimées à la consultation suivante du journal par un administrateur.</li>
          <li>Compte, règles, propositions, invitations et sessions&nbsp;: jusqu’à leur suppression ou celle du compte.</li>
          <li>Les sauvegardes de la base, si l’exploitant en fait, contiennent les numéros en clair et peuvent les garder plus longtemps.</li>
        </ul>

        <h3 :class="h3">
          Vos droits
        </h3>
        <p>
          Vous pouvez demander à l’exploitant de votre serveur l’accès, la rectification, l’effacement, la limitation et la portabilité de vos données,
          et vous opposer aux traitements fondés sur l’intérêt légitime.
          Vous pouvez aussi saisir la <a class="site-link" :href="dpcUrl">Data Protection Commission</a> irlandaise, ou l’autorité de protection des données de votre pays (en France, la CNIL).
        </p>

        <h3 :class="h3">
          Supprimer votre compte et vos données
        </h3>
        <p>
          Ouvrez <code>&lt;adresse de votre serveur&gt;/compte</code> (dans l’application&nbsp;: Paramètres, «&nbsp;Mon compte et mes données&nbsp;») pour télécharger vos données et supprimer votre compte.
          Selon le réglage de l’instance, il est supprimé tout de suite ou sur demande, traitée sous un mois.
          Peuvent subsister, sans lien avec le compte, la trace d’une révélation (début du numéro, 12 mois), un numéro déjà publié dans la liste partagée, et les journaux et sauvegardes de l’exploitant.
          Le détail est sur la page <a class="site-link" href="/account-deletion#fr">Supprimer son compte</a>.
          Désinstaller l’application efface les données du téléphone, pas celles du serveur.
          Pour une question sur l’application&nbsp;: <a class="site-link" :href="`mailto:${contact}`">{{ contact }}</a>.
        </p>
        <p><a class="site-link" :href="repoUrl">Le code source est public.</a></p>
      </article>

      <article id="en" lang="en" class="flex flex-col gap-sm border-t border-system-outline-variant pt-xl scroll-mt-lg">
        <h2 :class="h2">
          NoMoreCallCenter privacy policy
        </h2>
        <p>Last updated: 26 December 2026. NoMoreCallCenter Android app (package <code>net.neomatix.nmcc</code>) and its server, the “instance”.</p>

        <h3 :class="h3">
          Publisher, data controller and contact
        </h3>
        <p>
          Publisher of the app: Neo Matix Limited, incorporated in Ireland, company number 653828,
          Pod 2, The Old Station House, 15A Main Street, Blackrock, Co. Dublin, Ireland.
          Neo Matix receives no data from the app and offers no NoMoreCallCenter accounts to the public.
        </p>
        <p>
          <strong>Without a connected server, the app sends nothing.</strong> An account exists only if you connect the app to a server hosted by you or by someone else:
          the operator of that server is the controller of your data. Send your requests to them (usually the person who invited you).
        </p>
        <p>
          For questions about the app or this page: <a class="site-link" :href="`mailto:${contact}`">{{ contact }}</a>.
          If you write to us, Neo Matix processes your address and message to answer you (legitimate interest).
        </p>

        <h3 :class="h3">
          Visitors of nmcc.neomatix.ltd
        </h3>
        <p>
          The website nmcc.neomatix.ltd is hosted on a server run by Neo Matix. When you visit it, that server records technical request logs, such as your IP address, the date and the address (URL) requested.
          Neo Matix is the controller of this processing, based on its legitimate interest in the security of the website (Article 6(1)(f)), and keeps these logs only as long as needed for security.
          Reading this page sets no cookie. For these logs, exercise the rights described below by writing to <a class="site-link" :href="`mailto:${contact}`">{{ contact }}</a>.
        </p>

        <h3 :class="h3">
          What stays on your phone
        </h3>
        <ul>
          <li>A journal of the last 100 screened calls (number, rule applied, time, result) and the last screened call.</li>
          <li>Your rules, the block lists, your settings, the instance address, your e-mail and the session cookie.</li>
          <li>A queue of at most 200 calls and blocked SMS waiting to be sent. Signing out empties this queue. <strong>After version 0.4.0, it only fills while you are signed in to an instance and have agreed to sending; up to 0.4.0, calls screened before sign-in are kept there too and sent when you sign in.</strong></li>
          <li>Android backup, if you enabled it, may copy rules, lists, settings, instance address and e-mail. It does not copy the journal, the send queue or the session cookie.</li>
        </ul>

        <h3 :class="h3">
          Android permissions
        </h3>
        <ul>
          <li>Call screening: the app receives the number of incoming calls to allow or block them. Calls you make are neither recorded nor sent.</li>
          <li>Contacts (optional): if you grant access, the caller’s number, or a number you test, is compared with your contacts on the phone, whatever the setting. Your contacts always get through, except those you block yourself. Your contact list is never uploaded. Calls from your contacts are then screened, and their numbers sent like the others. <strong>Up to version 0.5.1, the comparison only happens with the “Contacts only” setting.</strong></li>
          <li>SMS (optional, receive and read; GitHub APK only, the Google Play version has no SMS permission): for each incoming SMS, the app reads the sender’s number to filter it. It neither stores nor sends message content and does not read stored messages. Only the sender of a blocked SMS is sent to the instance. If you have also granted contacts access, that number is compared with your contacts on the phone: SMS from your contacts get through, except from numbers you block yourself. <strong>Up to version 0.5.1, the SMS filter does not look at your contacts.</strong></li>
          <li>Notifications (optional, to tell you about a blocked call) and Internet access (to reach your instance).</li>
        </ul>

        <h3 :class="h3">
          What your server records
        </h3>
        <ul>
          <li>Account: name, e-mail address, password (stored hashed), role, creation and update dates, and the date of a deletion request.</li>
          <li>Sessions: token, IP address, browser or app (user agent), dates.</li>
          <li>Invitations: the invited e-mail address if given, token, expiry, author and the account created.</li>
          <li>Screened incoming calls (allowed or blocked) and blocked SMS: full number, its first eight digits, a keyed hash, the result, the time and the account.</li>
          <li>Personal rules: number or prefix, allow or block, duration and expiry.</li>
          <li>Proposals to the shared list: number or prefix, author, decision and who decided.</li>
          <li>Number reveals by an administrator: administrator, member, event, start of the number and time.</li>
          <li>The hosting (web server, proxy) may keep technical logs (IP address, time, address requested).</li>
        </ul>
        <p>Numbers may belong to other people (callers, senders). They have the same rights, described below.</p>

        <h3 :class="h3">
          Purposes and legal bases (GDPR, Article 6)
        </h3>
        <p>The operator of your server, as controller, determines these bases. For the uses the software is built for:</p>
        <ul>
          <li>Account, invitations, rule and list synchronisation, history and statistics: performance of the service you ask for (Article 6(1)(b)).</li>
          <li>Processing of caller and sender numbers (blocking unwanted calls, statistics, moderation of the shared list): legitimate interest in protection from unwanted calls and messages (Article 6(1)(f)).</li>
          <li>Security, sessions, technical logs and the reveal trace: legitimate interest in protecting the service and the data (Article 6(1)(f)).</li>
        </ul>

        <h3 :class="h3">
          Who sees what
        </h3>
        <ul>
          <li>You: your calls, rules and statistics.</li>
          <li>The instance administrator: accounts (e-mail, role), invitations, proposals, and for each call the account, time, result, first eight digits and a hash. They can reveal numbers one at a time, and each reveal is recorded. Shared-list proposals are shown to them in full, and viewing them is not recorded. By sending test numbers and comparing hashes, they could also find numbers without a trace.</li>
          <li>The person running the server: the whole database, where numbers are in clear.</li>
          <li>Other members: totals, the most frequent number prefixes and, for the 50 latest calls on the instance, the number prefix, time and result, without the account concerned. This is not anonymity. An approved proposal adds its number or prefix, in full, to the shared list that every member receives.</li>
        </ul>

        <h3 :class="h3">
          Hosting and sharing
        </h3>
        <p>
          The app only talks to the server whose address you enter. The software contains no advertising or analytics tool and does not sell data.
          Hosting, providers, backups and any transfer outside the European Economic Area depend on the operator of your server: ask them.
          Links to other sites (GitHub, ARCEP) are subject to their own policies.
        </p>

        <h3 :class="h3">
          Cookies
        </h3>
        <p>Only one kind of cookie, strictly necessary: the session cookie, set when you sign in. No advertising or analytics cookie.</p>

        <h3 :class="h3">
          Security
        </h3>
        <p>
          Hashed passwords, access by account, accounts by invitation, separate administrator rights, recorded reveals.
          Numbers are stored in clear in the database. The Google Play version only accepts an instance over HTTPS. The GitHub APK also accepts unencrypted HTTP: even then, use an HTTPS address anywhere outside your local network.
        </p>

        <h3 :class="h3">
          Retention
        </h3>
        <ul>
          <li>Recorded calls and SMS: 90 days by default (configurable on each instance). Deletion happens at the first activity on the instance after that period.</li>
          <li>Reveal records: 12 months, deleted the next time an administrator opens the event log.</li>
          <li>Account, rules, proposals, invitations and sessions: until they or the account are deleted.</li>
          <li>Database backups, if the operator makes any, contain numbers in clear and may keep them longer.</li>
        </ul>

        <h3 :class="h3">
          Your rights
        </h3>
        <p>
          You can ask the operator of your server for access, rectification, erasure, restriction and portability of your data,
          and object to processing based on legitimate interest.
          You can also lodge a complaint with the Irish <a class="site-link" :href="dpcUrl">Data Protection Commission</a>, or with the data protection authority of your country.
        </p>

        <h3 :class="h3">
          Deleting your account and data
        </h3>
        <p>
          Open <code>&lt;your server address&gt;/compte</code> (in the app: Settings, “Mon compte et mes données”) to download your data and delete your account.
          Depending on the instance setting, it is deleted at once or on request, processed within one month.
          What may remain, no longer linked to the account: a reveal record (start of the number, 12 months), a number already published in the shared list, and the operator’s logs and backups.
          Details are on the <a class="site-link" href="/account-deletion#en">account deletion page</a>.
          Uninstalling the app deletes the data on the phone, not on the server.
          For a question about the app: <a class="site-link" :href="`mailto:${contact}`">{{ contact }}</a>.
        </p>
        <p><a class="site-link" :href="repoUrl">The source code is public.</a></p>
      </article>
    </main>
  </div>
</template>
